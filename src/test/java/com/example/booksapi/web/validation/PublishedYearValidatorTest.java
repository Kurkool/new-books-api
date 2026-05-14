package com.example.booksapi.web.validation;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class PublishedYearValidatorTest {

    private final Clock fixedAt2026 = Clock.fixed(
            LocalDate.of(2026, 6, 1).atStartOfDay(ZoneId.of("UTC")).toInstant(),
            ZoneId.of("UTC"));

    private final PublishedYearValidator validator = new PublishedYearValidator(fixedAt2026);

    @Test
    void accepts_null_left_to_NotNull() {
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void rejects_year_1000_boundary_lower() {
        assertThat(validator.isValid(LocalDate.of(1000, 12, 31), null)).isFalse();
    }

    @Test
    void accepts_year_1001() {
        assertThat(validator.isValid(LocalDate.of(1001, 1, 1), null)).isTrue();
    }

    @Test
    void accepts_current_year_2026() {
        assertThat(validator.isValid(LocalDate.of(2026, 12, 31), null)).isTrue();
    }

    @Test
    void rejects_future_year_2027() {
        assertThat(validator.isValid(LocalDate.of(2027, 1, 1), null)).isFalse();
    }
}
