package com.example.bookservice.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record BookRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 120) String author,
        @NotNull @Pattern(regexp = "[0-9]{13}", message = "must be 13 digits") String isbn,
        @PublishedYear Integer publishedYear) {
}
