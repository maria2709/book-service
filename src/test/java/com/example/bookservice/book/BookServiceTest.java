package com.example.bookservice.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Instant EARLIER = Instant.parse("2025-01-01T00:00:00Z");
    private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Book EXISTING =
            new Book(ID, "Dune", "Frank Herbert", "9780441013593", 1965, EARLIER, EARLIER);

    @Mock
    private BookRepository repository;

    private BookService service;

    @BeforeEach
    void setUp() {
        service = new BookService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createSavesBookWithGeneratedIdAndTimestamps() {
        when(repository.save(any())).then(returnsFirstArg());

        Book book = service.create(new BookRequest("Emma", "Jane Austen", "9780141439587", 1815));

        assertThat(book.id()).isNotNull();
        assertThat(book).usingRecursiveComparison().ignoringFields("id").isEqualTo(
                new Book(null, "Emma", "Jane Austen", "9780141439587", 1815, NOW, NOW));
        verify(repository).save(book);
    }

    @Test
    void createRejectsDuplicateIsbn() {
        when(repository.existsByIsbn("9780441013593")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new BookRequest("Other", "Someone", "9780441013593", null)))
                .isInstanceOf(DuplicateIsbnException.class)
                .hasMessageContaining("9780441013593");
        verify(repository, never()).save(any());
    }

    @Test
    void findAllReturnsEveryBook() {
        when(repository.findAll()).thenReturn(List.of(EXISTING));

        assertThat(service.findAll()).containsExactly(EXISTING);
    }

    @Test
    void findByIdReturnsBook() {
        when(repository.findById(ID)).thenReturn(Optional.of(EXISTING));

        assertThat(service.findById(ID)).isEqualTo(EXISTING);
    }

    @Test
    void findByIdRejectsUnknownBook() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(ID))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining(ID.toString());
    }

    @Test
    void replaceOverwritesFieldsAndKeepsIdAndCreatedAt() {
        when(repository.findById(ID)).thenReturn(Optional.of(EXISTING));
        when(repository.save(any())).then(returnsFirstArg());

        Book replaced = service.replace(ID, new BookRequest("Emma", "Jane Austen", "9780141439587", null));

        assertThat(replaced).isEqualTo(
                new Book(ID, "Emma", "Jane Austen", "9780141439587", null, EARLIER, NOW));
        verify(repository).save(replaced);
    }

    @Test
    void replaceRejectsUnknownBookWithoutCreatingIt() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.replace(ID, new BookRequest("Emma", "Jane Austen", "9780141439587", null)))
                .isInstanceOf(BookNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void replaceRejectsIsbnOfAnotherBook() {
        when(repository.findById(ID)).thenReturn(Optional.of(EXISTING));
        when(repository.existsByIsbnAndIdNot("9780141439587", ID)).thenReturn(true);

        assertThatThrownBy(() -> service.replace(ID, new BookRequest("Emma", "Jane Austen", "9780141439587", null)))
                .isInstanceOf(DuplicateIsbnException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void deleteRemovesBook() {
        when(repository.existsById(ID)).thenReturn(true);

        service.delete(ID);

        verify(repository).deleteById(ID);
    }

    @Test
    void deleteRejectsUnknownBook() {
        when(repository.existsById(ID)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(ID)).isInstanceOf(BookNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    @Test
    void countReturnsNumberOfBooks() {
        when(repository.count()).thenReturn(3L);

        assertThat(service.count()).isEqualTo(3);
    }
}
