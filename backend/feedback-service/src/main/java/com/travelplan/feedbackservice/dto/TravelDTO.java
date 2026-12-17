package com.travelplan.feedbackservice.dto;

import java.time.Instant;

// only the travel fields this service needs
public record TravelDTO(
        String id,
        Instant end_date,
        String user_id) {
}
