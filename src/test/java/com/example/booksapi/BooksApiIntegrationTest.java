package com.example.booksapi;

import com.example.booksapi.repository.BookRepository;
import com.example.booksapi.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BooksApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired protected MockMvc mvc;
    @Autowired protected BookRepository bookRepository;

    @BeforeEach
    void cleanDatabase() {
        bookRepository.deleteAll();
    }

    @Test
    void post_creates_book_and_stores_gregorian_date() throws Exception {
        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"2569-05-14"}
                """;

        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.title").value("Title"))
            .andExpect(jsonPath("$.author").value("Somchai"))
            .andExpect(jsonPath("$.publishedDate").value("2569-05-14"));

        assertThat(bookRepository.findAll())
                .singleElement()
                .satisfies(b -> {
                    assertThat(b.getTitle()).isEqualTo("Title");
                    assertThat(b.getAuthor()).isEqualTo("Somchai");
                    assertThat(b.getPublishedDate()).isEqualTo(LocalDate.of(2026, 5, 14));
                });
    }

    @Test
    void post_400_for_blank_title() throws Exception {
        String body = """
                {"title":"","author":"Somchai","publishedDate":"2569-05-14"}
                """;
        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("title")));
    }

    @Test
    void post_400_for_blank_author() throws Exception {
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
    void post_400_for_year_at_lower_boundary() throws Exception {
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
    void post_400_for_malformed_date() throws Exception {
        String body = """
                {"title":"Title","author":"Somchai","publishedDate":"abc"}
                """;
        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Malformed JSON"));
    }

    @Test
    void get_returns_books_for_author_after_post() throws Exception {
        postBook("First",  "Somchai", "2569-05-14");
        postBook("Second", "Somchai", "2570-01-02");
        postBook("Other",  "Wichai",  "2568-12-31");

        mvc.perform(get("/books").param("author", "Somchai"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[?(@.title=='First')].publishedDate").value(
                    org.hamcrest.Matchers.contains("2569-05-14")))
            .andExpect(jsonPath("$[?(@.title=='Second')].publishedDate").value(
                    org.hamcrest.Matchers.contains("2570-01-02")));
    }

    @Test
    void get_returns_empty_array_for_unknown_author() throws Exception {
        mvc.perform(get("/books").param("author", "Nobody"))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void get_returns_400_when_author_param_missing() throws Exception {
        mvc.perform(get("/books"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Missing parameter"));
    }

    private void postBook(String title, String author, String beDate) throws Exception {
        String body = String.format(
                "{\"title\":\"%s\",\"author\":\"%s\",\"publishedDate\":\"%s\"}",
                title, author, beDate);
        mvc.perform(post("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated());
    }
}
