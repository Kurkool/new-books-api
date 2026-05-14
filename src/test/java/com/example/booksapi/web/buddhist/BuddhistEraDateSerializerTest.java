package com.example.booksapi.web.buddhist;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BuddhistEraDateSerializerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    record Holder(@BuddhistEraDate LocalDate publishedDate) {}

    @Test
    void serializes_Gregorian_2026_as_BE_2569() throws Exception {
        Holder holder = new Holder(LocalDate.of(2026, 5, 14));
        String json = mapper.writeValueAsString(holder);
        assertThat(json).isEqualTo("{\"publishedDate\":\"2569-05-14\"}");
    }

    @Test
    void serializes_Gregorian_1000_as_BE_1543() throws Exception {
        Holder holder = new Holder(LocalDate.of(1000, 1, 1));
        String json = mapper.writeValueAsString(holder);
        assertThat(json).isEqualTo("{\"publishedDate\":\"1543-01-01\"}");
    }

    @Test
    void serializes_null_as_json_null() throws Exception {
        Holder holder = new Holder(null);
        String json = mapper.writeValueAsString(holder);
        assertThat(json).isEqualTo("{\"publishedDate\":null}");
    }

    @Test
    void round_trip_preserves_date() throws Exception {
        Holder original = new Holder(LocalDate.of(2026, 12, 31));
        String json = mapper.writeValueAsString(original);
        Holder round = mapper.readValue(json, Holder.class);
        assertThat(round.publishedDate()).isEqualTo(original.publishedDate());
    }
}
