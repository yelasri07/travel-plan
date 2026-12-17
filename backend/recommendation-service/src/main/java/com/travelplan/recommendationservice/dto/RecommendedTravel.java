package com.travelplan.recommendationservice.dto;

import java.time.Instant;
import java.util.List;

import lombok.Builder;

// same JSON field names as a travel from travel-service,
// so the frontend can show it with the normal travel card
@Builder
public record RecommendedTravel(
        String id,
        String title,
        String description,
        double price,
        Instant start_date,
        Instant end_date,
        String user_id,
        List<String> media_url,
        String status) {
}
