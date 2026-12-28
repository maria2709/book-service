package com.example.bookservice.book;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A year from 1450 to the current year (UTC). Null is allowed. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PublishedYearValidator.class)
@interface PublishedYear {

    String message() default "must be between 1450 and the current year";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
