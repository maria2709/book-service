package com.example.bookservice.book;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface BookRepository {

    Book save(Book book);

    List<Book> findAll();

    Optional<Book> findById(UUID id);

    boolean existsById(UUID id);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, UUID id);

    void deleteById(UUID id);

    long count();
}
