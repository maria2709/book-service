package com.example.bookservice.book;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InMemoryBookRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

    private final InMemoryBookRepository repository = new InMemoryBookRepository();

    @Test
    void storesFindsCountsAndDeletesBooks() {
        Book book = repository.save(book("9780441013593"));

        assertThat(repository.findAll()).containsExactly(book);
        assertThat(repository.findById(book.id())).contains(book);
        assertThat(repository.existsById(book.id())).isTrue();
        assertThat(repository.count()).isEqualTo(1);

        repository.deleteById(book.id());

        assertThat(repository.findAll()).isEmpty();
        assertThat(repository.findById(book.id())).isEmpty();
        assertThat(repository.existsById(book.id())).isFalse();
        assertThat(repository.count()).isZero();
    }

    @Test
    void savingSameIdReplacesBook() {
        Book book = repository.save(book("9780441013593"));
        Book changed = repository.save(
                new Book(book.id(), "Changed", "Author", "9780441013593", null, NOW, NOW));

        assertThat(repository.findAll()).containsExactly(changed);
    }

    @Test
    void detectsIsbnInUse() {
        Book book = repository.save(book("9780441013593"));

        assertThat(repository.existsByIsbn("9780441013593")).isTrue();
        assertThat(repository.existsByIsbn("9780141439587")).isFalse();
        assertThat(repository.existsByIsbnAndIdNot("9780441013593", book.id())).isFalse();
        assertThat(repository.existsByIsbnAndIdNot("9780441013593", UUID.randomUUID())).isTrue();
    }

    private static Book book(String isbn) {
        return new Book(UUID.randomUUID(), "Title", "Author", isbn, 2000, NOW, NOW);
    }
}
