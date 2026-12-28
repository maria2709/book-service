package com.example.bookservice.book;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Temporary storage, replaced by PostgreSQL in phase 3. */
@Repository
class InMemoryBookRepository implements BookRepository {

    private final Map<UUID, Book> books = new ConcurrentHashMap<>();

    @Override
    public Book save(Book book) {
        books.put(book.id(), book);
        return book;
    }

    @Override
    public List<Book> findAll() {
        return List.copyOf(books.values());
    }

    @Override
    public Optional<Book> findById(UUID id) {
        return Optional.ofNullable(books.get(id));
    }

    @Override
    public boolean existsById(UUID id) {
        return books.containsKey(id);
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        return books.values().stream().anyMatch(book -> book.isbn().equals(isbn));
    }

    @Override
    public boolean existsByIsbnAndIdNot(String isbn, UUID id) {
        return books.values().stream()
                .anyMatch(book -> book.isbn().equals(isbn) && !book.id().equals(id));
    }

    @Override
    public void deleteById(UUID id) {
        books.remove(id);
    }

    @Override
    public long count() {
        return books.size();
    }
}
