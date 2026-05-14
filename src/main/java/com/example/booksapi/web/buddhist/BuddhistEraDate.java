package com.example.booksapi.web.buddhist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker for fields whose date value uses the Buddhist Era calendar on the JSON boundary
 * (BE = CE + 543). Apply alongside Jackson's {@code @JsonDeserialize(using = BuddhistEraDateDeserializer.class)}
 * and {@code @JsonSerialize(using = BuddhistEraDateSerializer.class)} on the field.
 */
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
public @interface BuddhistEraDate {
}
