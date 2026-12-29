package com.example.bookservice.book;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BookService {

    private static final String UNIQUE_ISBN_CONSTRAINT = "uk_books_isbn";

    private final BookRepository repository;
    private final Clock clock;

    BookService(BookRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    Book create(BookRequest request) {
        if (repository.existsByIsbn(request.isbn())) {
            throw new DuplicateIsbnException(request.isbn());
        }
        Instant now = now();
        return save(new Book(
                UUID.randomUUID(),
                request.title(),
                request.author(),
                request.isbn(),
                request.publishedYear(),
                now,
                now));
    }

    List<Book> findAll() {
        return repository.findAll();
    }

    Book findById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    @Transactional
    Book replace(UUID id, BookRequest request) {
        Book existing = findById(id);
        if (repository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new DuplicateIsbnException(request.isbn());
        }
        return save(new Book(
                id,
                request.title(),
                request.author(),
                request.isbn(),
                request.publishedYear(),
                existing.createdAt(),
                now()));
    }

    @Transactional
    void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        repository.deleteById(id);
    }

    long count() {
        return repository.count();
    }

    /** Two simultaneous requests can both pass the ISBN check, so the database has the final say. */
    private Book save(Book book) {
        try {
            return repository.saveAndFlush(book);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && UNIQUE_ISBN_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new DuplicateIsbnException(book.isbn());
            }
            throw exception;
        }
    }

    /** PostgreSQL stores microseconds, so drop anything finer to return exactly what is stored. */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
