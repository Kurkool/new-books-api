package com.example.booksapi.web.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Year;

public class PublishedYearValidator implements ConstraintValidator<ValidPublishedYear, LocalDate> {

    private final Clock clock;

    @Autowired
    public PublishedYearValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int year = value.getYear();
        int currentYear = Year.now(clock).getValue();
        return year > 1000 && year <= currentYear;
    }
}
