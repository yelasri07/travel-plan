package com.travelplan.travelservice.validators;

import com.travelplan.travelservice.dto.TravelDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TravelDatesValidator
        implements ConstraintValidator<ValidTravelDates, TravelDTO.TravelInput> {

    @Override
    public boolean isValid(
            TravelDTO.TravelInput input,
            ConstraintValidatorContext context) {
        if (input == null ||
                input.start_date() == null ||
                input.end_date() == null) {
            return true;
        }

        if (input.end_date().isAfter(input.start_date())) {
            return true;
        }

        context.disableDefaultConstraintViolation();

        context.buildConstraintViolationWithTemplate(
                "End date must be after start date")
                .addPropertyNode("end_date")
                .addConstraintViolation();

        return false;
    }
}