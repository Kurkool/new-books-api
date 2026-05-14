package com.example.booksapi.web.dto;

import com.example.booksapi.web.buddhist.BuddhistEraDate;

import java.time.LocalDate;

public record BookResponse(
        Long id,
        String title,
        String author,
        @BuddhistEraDate LocalDate publishedDate
) {}
