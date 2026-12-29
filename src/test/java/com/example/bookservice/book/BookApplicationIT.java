package com.example.bookservice.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookservice.BookServiceApplication;
import com.example.bookservice.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** The whole application, from HTTP request to PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BookApplicationIT {

    private static final BookRequest DUNE = new BookRequest("Dune", "Frank Herbert", "9780441013593", 1965);
    private static final String DUNE_JSON = """
            {"title":"Dune","author":"Frank Herbert","isbn":"9780441013593","publishedYear":1965}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository repository;

    @Autowired
    private PostgreSQLContainer postgres;

    @AfterEach
    void deleteBooks() {
        repository.deleteAll();
    }

    @Test
    void createsReadsReplacesAndDeletesBook() throws Exception {
        String created = mockMvc.perform(post("/books").contentType(MediaType.APPLICATION_JSON).content(DUNE_JSON))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Book stored = repository.findAll().getFirst();

        mockMvc.perform(get("/books/{id}", stored.id()))
                .andExpect(status().isOk())
                .andExpect(content().json(created));

        mockMvc.perform(put("/books/{id}", stored.id()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Emma","author":"Jane Austen","isbn":"9780141439587"}"""))
                .andExpect(status().isOk());
        Book replaced = repository.findById(stored.id()).orElseThrow();
        assertThat(replaced.title()).isEqualTo("Emma");
        assertThat(replaced.author()).isEqualTo("Jane Austen");
        assertThat(replaced.isbn()).isEqualTo("9780141439587");
        assertThat(replaced.publishedYear()).isNull();
        assertThat(replaced.createdAt()).isEqualTo(stored.createdAt());
        assertThat(replaced.updatedAt()).isAfter(stored.updatedAt());

        mockMvc.perform(get("/books/count")).andExpect(jsonPath("$.count").value(1));
        mockMvc.perform(delete("/books/{id}", stored.id())).andExpect(status().isNoContent());
        mockMvc.perform(get("/books/{id}", stored.id())).andExpect(status().isNotFound());
        mockMvc.perform(get("/books/count")).andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void simultaneousRequestsWithSameIsbnCreateOneBook() throws Exception {
        int requests = 8;
        CyclicBarrier start = new CyclicBarrier(requests);
        List<Integer> statuses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return mockMvc.perform(
                                    post("/books").contentType(MediaType.APPLICATION_JSON).content(DUNE_JSON))
                            .andReturn().getResponse().getStatus();
                }));
            }
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
        }

        assertThat(statuses).containsOnly(201, 409).containsOnlyOnce(201);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void booksSurviveApplicationRestart() {
        Book created;
        try (ConfigurableApplicationContext firstRun = startApplication()) {
            created = firstRun.getBean(BookService.class).create(DUNE);
        }

        try (ConfigurableApplicationContext secondRun = startApplication()) {
            assertThat(secondRun.getBean(BookService.class).findById(created.id()))
                    .usingRecursiveComparison().isEqualTo(created);
        }
    }

    private ConfigurableApplicationContext startApplication() {
        return new SpringApplicationBuilder(BookServiceApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=" + postgres.getJdbcUrl(),
                "--spring.datasource.username=" + postgres.getUsername(),
                "--spring.datasource.password=" + postgres.getPassword());
    }
}
