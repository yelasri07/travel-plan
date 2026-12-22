package com.travel_plan.booking_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TravelDTO(
        String id,
        BigDecimal price,
        Instant start_date,
        Instant end_date,
        String user_id) {
}