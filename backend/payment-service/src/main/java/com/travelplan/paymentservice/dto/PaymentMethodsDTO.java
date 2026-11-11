package com.travelplan.paymentservice.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.travelplan.paymentservice.models.enums.PaymentMethodStatus;
import com.travelplan.paymentservice.models.enums.PaymentProvider;

import jakarta.validation.constraints.Size;
import lombok.Builder;

public class PaymentMethodsDTO {
    
    public record PaymentMethodsInput(
        PaymentProvider provider,
        @Size(max = 500, message = "Description must not exceed 150 characters")
        String description
    ) {
    }
    
    @Builder
    @JsonInclude(Include.NON_NULL)
    public record PaymentMethodsOutput(
        String id,
        PaymentProvider provider,
        PaymentMethodStatus status,
        Instant created_at,
        Instant updated_at
    ) {
    }

}
