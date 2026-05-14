package com.example.booksapi.web.buddhist;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class BuddhistEraDateDeserializer extends ValueDeserializer<LocalDate> {

    private static final int BE_OFFSET = 543;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public LocalDate deserialize(JsonParser p, DeserializationContext ctxt) {
        String text = p.getValueAsString();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            LocalDate beDate = LocalDate.parse(text, FORMAT);
            return beDate.minusYears(BE_OFFSET);
        } catch (DateTimeParseException ex) {
            throw DatabindException.from(p,
                    "publishedDate must be in yyyy-MM-dd format", ex);
        } catch (DateTimeException ex) {
            throw DatabindException.from(p,
                    "publishedDate is not a valid calendar date", ex);
        }
    }
}
