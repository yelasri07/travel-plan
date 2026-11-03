package com.travel_plan.booking_service.dto;

import java.math.BigDecimal;

public record TravelDTO(
    String id,
    BigDecimal price
) {
}