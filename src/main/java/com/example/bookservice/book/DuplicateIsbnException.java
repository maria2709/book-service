package com.example.bookservice.book;

class DuplicateIsbnException extends RuntimeException {

    DuplicateIsbnException(String isbn) {
        super("A book with ISBN " + isbn + " already exists");
    }
}
