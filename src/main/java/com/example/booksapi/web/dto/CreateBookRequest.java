package com.example.booksapi.web.dto;

import com.example.booksapi.web.buddhist.BuddhistEraDate;
import com.example.booksapi.web.validation.ValidPublishedYear;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateBookRequest(
        @NotBlank(message = "title must not be blank")
        String title,

        @NotBlank(message = "author must not be blank")
        String author,

        @NotNull(message = "publishedDate is required")
        @BuddhistEraDate
        @ValidPublishedYear
        LocalDate publishedDate
) {}
