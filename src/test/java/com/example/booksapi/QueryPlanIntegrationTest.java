package com.example.booksapi;

import com.example.booksapi.domain.Book;
import com.example.booksapi.repository.BookRepository;
import com.example.booksapi.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class QueryPlanIntegrationTest extends AbstractIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private BookRepository bookRepository;

    @BeforeEach
    void seed() {
        bookRepository.deleteAll();
        List<Book> rows = IntStream.range(0, 500)
                .mapToObj(i -> new Book(
                        null,
                        "Title " + i,
                        "Author " + (i % 50),
                        LocalDate.of(2020, 1, 1).plusDays(i)))
                .toList();
        bookRepository.saveAll(rows);
        jdbc.execute("ANALYZE TABLE books");
    }

    @Test
    void author_lookup_uses_idx_books_author_and_not_full_scan() {
        List<Map<String, Object>> plan = jdbc.queryForList(
                "EXPLAIN SELECT id, title, author, published_date " +
                "FROM books WHERE author = ?", "Author 7");

        assertThat(plan).hasSize(1);
        Map<String, Object> row = plan.get(0);

        String accessType = String.valueOf(row.get("type"));
        String key        = String.valueOf(row.get("key"));

        assertThat(accessType)
                .as("EXPLAIN type must not be ALL (full scan)")
                .isEqualToIgnoringCase("ref");
        assertThat(key)
                .as("EXPLAIN must report the author index")
                .isEqualTo("idx_books_author");
    }
}
