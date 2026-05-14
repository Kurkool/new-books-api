package com.example.booksapi.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PublishedYearValidator.class)
public @interface ValidPublishedYear {

    String message() default "publishedDate year must be greater than 1543 and not in the future";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
