package com.example.bookservice.book;

import java.time.Instant;
import java.util.UUID;

record Book(
        UUID id,
        String title,
        String author,
        String isbn,
        Integer publishedYear,
        Instant createdAt,
        Instant updatedAt) {
}
