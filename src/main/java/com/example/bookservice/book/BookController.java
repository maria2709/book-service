package com.example.bookservice.book;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
        Book book = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{bookId}")
                .buildAndExpand(book.id())
                .toUri();
        return ResponseEntity.created(location).body(BookResponse.from(book));
    }

    @GetMapping
    List<BookResponse> findAll() {
        return service.findAll().stream().map(BookResponse::from).toList();
    }

    @GetMapping("/{bookId}")
    BookResponse findById(@PathVariable UUID bookId) {
        return BookResponse.from(service.findById(bookId));
    }

    @PutMapping("/{bookId}")
    BookResponse replace(@PathVariable UUID bookId, @Valid @RequestBody BookRequest request) {
        return BookResponse.from(service.replace(bookId, request));
    }

    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID bookId) {
        service.delete(bookId);
    }

    @GetMapping("/count")
    BookCountResponse count() {
        return new BookCountResponse(service.count());
    }
}
