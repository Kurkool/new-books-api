package com.example.booksapi.web;

import com.example.booksapi.service.BookService;
import com.example.booksapi.web.dto.BookResponse;
import com.example.booksapi.web.dto.CreateBookRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @PostMapping
    public ResponseEntity<BookResponse> create(@Valid @RequestBody CreateBookRequest request) {
        BookResponse response = bookService.create(request);
        return ResponseEntity
                .created(URI.create("/books/" + response.id()))
                .body(response);
    }

    @GetMapping
    public List<BookResponse> findByAuthor(@RequestParam String author) {
        return bookService.findByAuthor(author);
    }
}
