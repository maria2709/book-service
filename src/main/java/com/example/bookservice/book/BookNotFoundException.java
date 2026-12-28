package com.example.bookservice.book;

import java.util.UUID;

class BookNotFoundException extends RuntimeException {

    BookNotFoundException(UUID id) {
        super("Book " + id + " was not found");
    }
}
