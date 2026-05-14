package com.example.booksapi.web.dto;

import com.example.booksapi.web.buddhist.BuddhistEraDate;
import com.example.booksapi.web.buddhist.BuddhistEraDateDeserializer;
import com.example.booksapi.web.buddhist.BuddhistEraDateSerializer;
import com.example.booksapi.web.validation.ValidPublishedYear;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

import java.time.LocalDate;

public record CreateBookRequest(
        @NotBlank(message = "title must not be blank")
        String title,

        @NotBlank(message = "author must not be blank")
        String author,

        @NotNull(message = "publishedDate is required")
        @BuddhistEraDate
        @JsonDeserialize(using = BuddhistEraDateDeserializer.class)
        @JsonSerialize(using = BuddhistEraDateSerializer.class)
        @ValidPublishedYear
        LocalDate publishedDate
) {}
