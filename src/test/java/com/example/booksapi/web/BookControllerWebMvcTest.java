package com.example.booksapi.web;

import com.example.booksapi.service.BookService;
import com.example.booksapi.web.dto.BookResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
@Import(BookControllerWebMvcTest.TestClockConfig.class)
class BookControllerWebMvcTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private BookService bookService;

    @TestConfiguration
    static class TestClockConfig {
        @Bean
        Clock clock() {
            return Clock.fixed(
                    LocalDate.of(2026, 6, 1).atStartOfDay(ZoneId.of("UTC")).toInstant(),
                    ZoneId.of("UTC"));
        }
    }

    @Test
    void post_returns_201_with_body_and_location_for_valid_request() throws Exception {
        given(bookService.create(any())).willReturn(
                new BookResponse(42L, "Title", "Somchai", LocalDate.of(2026, 5, 14)));

        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"2569-05-14"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/books/42"))
            .andExpect(jsonPath("$.id").value(42))
            .andExpect(jsonPath("$.publishedDate").value("2569-05-14"));
    }

    @Test
    void post_returns_400_for_blank_title() throws Exception {
        String body = """
                {"title":"","author":"Somchai","publishedDate":"2569-05-14"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("title")));
    }

    @Test
    void post_returns_400_for_blank_author() throws Exception {
        String body = """
                {"title":"Title","author":"","publishedDate":"2569-05-14"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("author")));
    }

    @Test
    void post_returns_400_for_year_at_lower_boundary() throws Exception {
        // BE 1543 = CE 1000 - rejected (rule is year > 1000)
        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"1543-01-01"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].message").value(
                    "publishedDate year must be greater than 1543 and not in the future"));
    }

    @Test
    void post_returns_400_for_future_year() throws Exception {
        // BE 2570 = CE 2027 - in the future relative to fixed clock 2026-06-01
        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"2570-01-01"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("publishedDate"));
    }

    @Test
    void post_returns_400_for_malformed_date() throws Exception {
        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"not-a-date"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Malformed JSON"));
    }

    @Test
    void get_returns_200_with_list_for_matching_author() throws Exception {
        given(bookService.findByAuthor("Somchai")).willReturn(List.of(
                new BookResponse(1L, "A", "Somchai", LocalDate.of(2026, 5, 14)),
                new BookResponse(2L, "B", "Somchai", LocalDate.of(2027, 1, 2))));

        mvc.perform(get("/books").param("author", "Somchai"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].publishedDate").value("2569-05-14"))
            .andExpect(jsonPath("$[1].publishedDate").value("2570-01-02"));
    }

    @Test
    void get_returns_empty_array_for_unknown_author() throws Exception {
        given(bookService.findByAuthor("Nobody")).willReturn(List.of());

        mvc.perform(get("/books").param("author", "Nobody"))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void get_returns_400_when_author_param_missing() throws Exception {
        mvc.perform(get("/books"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Missing parameter"))
            .andExpect(jsonPath("$.detail").value("Required parameter 'author' is missing"));
    }
}
