package com.example.booksapi.web.buddhist;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BuddhistEraDateDeserializerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    record Holder(@BuddhistEraDate LocalDate publishedDate) {}

    @Test
    void deserializes_BE_2569_as_Gregorian_2026() throws Exception {
        Holder result = mapper.readValue(
                "{\"publishedDate\":\"2569-05-14\"}", Holder.class);
        assertThat(result.publishedDate()).isEqualTo(LocalDate.of(2026, 5, 14));
    }

    @Test
    void deserializes_BE_1543_as_Gregorian_1000() throws Exception {
        Holder result = mapper.readValue(
                "{\"publishedDate\":\"1543-01-01\"}", Holder.class);
        assertThat(result.publishedDate()).isEqualTo(LocalDate.of(1000, 1, 1));
    }

    @Test
    void rejects_malformed_date_string() {
        assertThatThrownBy(() ->
                mapper.readValue("{\"publishedDate\":\"not-a-date\"}", Holder.class))
                .isInstanceOf(JsonMappingException.class)
                .hasMessageContaining("yyyy-MM-dd");
    }

    @Test
    void rejects_invalid_calendar_date() {
        assertThatThrownBy(() ->
                mapper.readValue("{\"publishedDate\":\"2569-02-30\"}", Holder.class))
                .isInstanceOf(JsonMappingException.class);
    }
}
