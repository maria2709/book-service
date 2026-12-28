package com.example.bookservice.book;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Clock;
import java.time.Year;

class PublishedYearValidator implements ConstraintValidator<PublishedYear, Integer> {

    private static final int EARLIEST_YEAR = 1450;

    private final Clock clock;

    PublishedYearValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isValid(Integer year, ConstraintValidatorContext context) {
        return year == null || (year >= EARLIEST_YEAR && year <= Year.now(clock).getValue());
    }
}
