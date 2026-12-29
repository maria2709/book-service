package com.example.bookservice.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.bookservice.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class BookRepositoryIT {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00.123456Z");

    @Autowired
    private BookRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void migrationIsApplied() {
        assertThat(jdbc.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success", String.class)).contains("1");
    }

    @Test
    void storesFindsCountsAndDeletesBooks() {
        Book book = saveAndDetach(book("9780441013593"));

        assertThat(repository.findAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(book);
        assertThat(repository.findById(book.id())).get().usingRecursiveComparison().isEqualTo(book);
        assertThat(repository.existsById(book.id())).isTrue();
        assertThat(repository.count()).isEqualTo(1);

        repository.deleteById(book.id());
        repository.flush();

        assertThat(repository.findAll()).isEmpty();
        assertThat(repository.findById(book.id())).isEmpty();
        assertThat(repository.existsById(book.id())).isFalse();
        assertThat(repository.count()).isZero();
    }

    @Test
    void savingSameIdReplacesBook() {
        Book book = saveAndDetach(book("9780441013593"));
        Book changed = saveAndDetach(
                new Book(book.id(), "Changed", "Someone", "9780141439587", null, NOW, NOW.plusSeconds(1)));

        assertThat(repository.findAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(changed);
    }

    @Test
    void detectsIsbnInUse() {
        Book book = saveAndDetach(book("9780441013593"));

        assertThat(repository.existsByIsbn("9780441013593")).isTrue();
        assertThat(repository.existsByIsbn("9780141439587")).isFalse();
        assertThat(repository.existsByIsbnAndIdNot("9780441013593", book.id())).isFalse();
        assertThat(repository.existsByIsbnAndIdNot("9780441013593", UUID.randomUUID())).isTrue();
    }

    @Test
    void databaseRejectsDuplicateIsbn() {
        saveAndDetach(book("9780441013593"));

        assertThatThrownBy(() -> repository.saveAndFlush(book("9780441013593")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_books_isbn");
    }

    @ParameterizedTest
    @ValueSource(strings = {"title", "author", "isbn", "created_at", "updated_at"})
    void databaseRejectsMissingRequiredValue(String column) {
        Book book = saveAndDetach(book("9780441013593"));

        assertThatThrownBy(() -> jdbc.update("UPDATE books SET " + column + " = NULL WHERE id = ?", book.id()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(column);
    }

    /** Clears Hibernate's cache so that later reads really come from the database. */
    private Book saveAndDetach(Book book) {
        repository.saveAndFlush(book);
        entityManager.clear();
        return book;
    }

    private static Book book(String isbn) {
        return new Book(UUID.randomUUID(), "Title", "Author", isbn, 2000, NOW, NOW);
    }
}
