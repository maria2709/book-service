package com.example.bookservice.book;

import java.time.Instant;
import java.util.UUID;

record BookResponse(
        UUID id,
        String title,
        String author,
        String isbn,
        Integer publishedYear,
        Instant createdAt,
        Instant updatedAt) {

    static BookResponse from(Book book) {
        return new BookResponse(
                book.id(),
                book.title(),
                book.author(),
                book.isbn(),
                book.publishedYear(),
                book.createdAt(),
                book.updatedAt());
    }
}
