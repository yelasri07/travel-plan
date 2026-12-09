package com.travelplan.paymentservice.dto;

import java.math.BigDecimal;

import com.travelplan.paymentservice.models.enums.PaymentStatus;

import lombok.Builder;

public class PaymentDto {

    @Builder 
    public static record PaymentOutput(
            String id,
            BigDecimal price,
            String manager_id,
            String user_id,
            String travel_id,
            PaymentStatus status) {
    }

}
