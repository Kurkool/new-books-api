package com.example.booksapi.web.buddhist;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class BuddhistEraDateDeserializer extends JsonDeserializer<LocalDate> {

    private static final int BE_OFFSET = 543;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public LocalDate deserialize(JsonParser p, DeserializationContext ctxt)
            throws IOException {
        String text = p.getValueAsString();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            LocalDate beDate = LocalDate.parse(text, FORMAT);
            return beDate.minusYears(BE_OFFSET);
        } catch (DateTimeParseException ex) {
            throw JsonMappingException.from(p,
                    "publishedDate must be in yyyy-MM-dd format", ex);
        } catch (DateTimeException ex) {
            throw JsonMappingException.from(p,
                    "publishedDate is not a valid calendar date", ex);
        }
    }
}
