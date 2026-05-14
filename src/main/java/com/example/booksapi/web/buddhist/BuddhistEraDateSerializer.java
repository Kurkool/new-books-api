package com.example.booksapi.web.buddhist;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class BuddhistEraDateSerializer extends ValueSerializer<LocalDate> {

    private static final int BE_OFFSET = 543;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public void serialize(LocalDate value, JsonGenerator gen, SerializationContext ctxt) {
        if (value == null) {
            gen.writeNull();
            return;
        }
        gen.writeString(value.plusYears(BE_OFFSET).format(FORMAT));
    }
}
