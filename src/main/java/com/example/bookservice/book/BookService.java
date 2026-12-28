package com.example.bookservice.book;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;
    private final Clock clock;

    BookService(BookRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    Book create(BookRequest request) {
        if (repository.existsByIsbn(request.isbn())) {
            throw new DuplicateIsbnException(request.isbn());
        }
        Instant now = clock.instant();
        return repository.save(new Book(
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

    Book replace(UUID id, BookRequest request) {
        Book existing = findById(id);
        if (repository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new DuplicateIsbnException(request.isbn());
        }
        return repository.save(new Book(
                id,
                request.title(),
                request.author(),
                request.isbn(),
                request.publishedYear(),
                existing.createdAt(),
                clock.instant()));
    }

    void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        repository.deleteById(id);
    }

    long count() {
        return repository.count();
    }
}
