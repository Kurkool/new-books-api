package com.example.booksapi.web.dto;

import com.example.booksapi.web.buddhist.BuddhistEraDate;
import com.example.booksapi.web.buddhist.BuddhistEraDateDeserializer;
import com.example.booksapi.web.buddhist.BuddhistEraDateSerializer;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

import java.time.LocalDate;

public record BookResponse(
        Long id,
        String title,
        String author,
        @BuddhistEraDate
        @JsonDeserialize(using = BuddhistEraDateDeserializer.class)
        @JsonSerialize(using = BuddhistEraDateSerializer.class)
        LocalDate publishedDate
) {}
