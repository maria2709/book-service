package com.example.bookservice.book;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WebMvcTest(BookController.class)
class BookControllerTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Book BOOK = new Book(
            ID, "Dune", "Frank Herbert", "9780441013593", 1965, Instant.parse("2025-01-01T00:00:00Z"), NOW);
    private static final BookRequest REQUEST =
            new BookRequest("Dune", "Frank Herbert", "9780441013593", 1965);
    private static final String VALID_BODY = body("\"Dune\"", "\"Frank Herbert\"", "\"9780441013593\"", "1965");

    @TestConfiguration
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService service;

    @Test
    void createReturnsBookAndLocation() throws Exception {
        when(service.create(REQUEST)).thenReturn(BOOK);

        ResultActions result = mockMvc.perform(
                        post("/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/books/" + ID));
        expectBook(result);
    }

    @Test
    void createReturns409ForDuplicateIsbn() throws Exception {
        when(service.create(any())).thenThrow(new DuplicateIsbnException("9780441013593"));

        expectProblem(send(HttpMethod.POST, "/books", VALID_BODY), 409)
                .andExpect(jsonPath("$.detail").value("A book with ISBN 9780441013593 already exists"));
    }

    @Test
    void findAllReturnsBooks() throws Exception {
        when(service.findAll()).thenReturn(List.of(BOOK));

        mockMvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ID.toString()));
    }

    @Test
    void findAllReturnsEmptyArrayWhenThereAreNoBooks() throws Exception {
        when(service.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/books")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void findByIdReturnsBook() throws Exception {
        when(service.findById(ID)).thenReturn(BOOK);

        expectBook(mockMvc.perform(get("/books/{id}", ID)).andExpect(status().isOk()));
    }

    @Test
    void findByIdReturns404ForUnknownBook() throws Exception {
        when(service.findById(ID)).thenThrow(new BookNotFoundException(ID));

        expectProblem(mockMvc.perform(get("/books/{id}", ID)), 404)
                .andExpect(jsonPath("$.detail").value("Book " + ID + " was not found"));
    }

    @Test
    void replaceReturnsBook() throws Exception {
        when(service.replace(ID, REQUEST)).thenReturn(BOOK);

        expectBook(send(HttpMethod.PUT, "/books/" + ID, VALID_BODY).andExpect(status().isOk()));
    }

    @Test
    void replaceWithoutPublishedYearClearsIt() throws Exception {
        BookRequest withoutYear = new BookRequest("Dune", "Frank Herbert", "9780441013593", null);
        when(service.replace(ID, withoutYear)).thenReturn(
                new Book(ID, "Dune", "Frank Herbert", "9780441013593", null, NOW, NOW));

        send(HttpMethod.PUT, "/books/" + ID,
                "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"isbn\":\"9780441013593\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedYear").value(nullValue()));
    }

    @Test
    void replaceReturns404ForUnknownBook() throws Exception {
        when(service.replace(eq(ID), any())).thenThrow(new BookNotFoundException(ID));

        expectProblem(send(HttpMethod.PUT, "/books/" + ID, VALID_BODY), 404);
    }

    @Test
    void replaceReturns409ForDuplicateIsbn() throws Exception {
        when(service.replace(eq(ID), any())).thenThrow(new DuplicateIsbnException("9780441013593"));

        expectProblem(send(HttpMethod.PUT, "/books/" + ID, VALID_BODY), 409);
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/books/{id}", ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).delete(ID);
    }

    @Test
    void deleteReturns404ForUnknownBook() throws Exception {
        doThrow(new BookNotFoundException(ID)).when(service).delete(ID);

        expectProblem(mockMvc.perform(delete("/books/{id}", ID)), 404);
    }

    @Test
    void countReturnsNumberOfBooks() throws Exception {
        when(service.count()).thenReturn(0L);

        mockMvc.perform(get("/books/count"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"count\":0}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void malformedIdReturns400(String method) throws Exception {
        expectProblem(send(HttpMethod.valueOf(method), "/books/not-a-uuid", VALID_BODY), 400);
        verifyNoInteractions(service);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("invalidBodies")
    void createRejectsInvalidField(String field, String body) throws Exception {
        expectProblem(send(HttpMethod.POST, "/books", body), 400)
                .andExpect(jsonPath("$.errors." + field).isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1));
        verifyNoInteractions(service);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("invalidBodies")
    void replaceRejectsInvalidField(String field, String body) throws Exception {
        expectProblem(send(HttpMethod.PUT, "/books/" + ID, body), 400)
                .andExpect(jsonPath("$.errors." + field).isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1));
        verifyNoInteractions(service);
    }

    static Stream<Arguments> invalidBodies() {
        String title = "\"Dune\"";
        String author = "\"Frank Herbert\"";
        String isbn = "\"9780441013593\"";
        return Stream.of(
                Arguments.of("title", body("null", author, isbn, "1965")),
                Arguments.of("title", body("\"  \"", author, isbn, "1965")),
                Arguments.of("title", body(quoted(201), author, isbn, "1965")),
                Arguments.of("author", body(title, "null", isbn, "1965")),
                Arguments.of("author", body(title, "\"  \"", isbn, "1965")),
                Arguments.of("author", body(title, quoted(121), isbn, "1965")),
                Arguments.of("isbn", body(title, author, "null", "1965")),
                Arguments.of("isbn", body(title, author, "\"978044101359\"", "1965")),
                Arguments.of("isbn", body(title, author, "\"97804410135933\"", "1965")),
                Arguments.of("isbn", body(title, author, "\"978044101359X\"", "1965")),
                Arguments.of("publishedYear", body(title, author, isbn, "1449")),
                Arguments.of("publishedYear", body(title, author, isbn, "2027")));
    }

    @ParameterizedTest
    @MethodSource("boundaryBodies")
    void createAcceptsBoundaryValues(String body) throws Exception {
        when(service.create(any())).thenReturn(BOOK);

        send(HttpMethod.POST, "/books", body).andExpect(status().isCreated());
    }

    static Stream<String> boundaryBodies() {
        return Stream.of(
                body(quoted(200), quoted(120), "\"9780441013593\"", "1450"),
                body(quoted(1), quoted(1), "\"0000000000000\"", "2026"),
                body("\"Dune\"", "\"Frank Herbert\"", "\"9780441013593\"", "null"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{not json", "{\"publishedYear\":\"abc\"}"})
    void createReturns400ForUnreadableBody(String body) throws Exception {
        expectProblem(send(HttpMethod.POST, "/books", body), 400);
        verifyNoInteractions(service);
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.request(method, path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static void expectBook(ResultActions result) throws Exception {
        result.andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.title").value("Dune"))
                .andExpect(jsonPath("$.author").value("Frank Herbert"))
                .andExpect(jsonPath("$.isbn").value("9780441013593"))
                .andExpect(jsonPath("$.publishedYear").value(1965))
                .andExpect(jsonPath("$.createdAt").value("2025-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-06-01T10:00:00Z"));
    }

    private static ResultActions expectProblem(ResultActions result, int status) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }

    private static String body(String title, String author, String isbn, String year) {
        return """
                {"title":%s,"author":%s,"isbn":%s,"publishedYear":%s}""".formatted(title, author, isbn, year);
    }

    private static String quoted(int length) {
        return "\"" + "a".repeat(length) + "\"";
    }
}
