package com.travelplan.mediaservice.validations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = MediaValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidMedia {
    String message() default "Invalid media files provided";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}