package com.travelplan.searchservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// the JSON messages this service reads from Kafka
public class EventDTO {

    // sent by travel-service when a travel is created or updated.
    // recommendation-service reads the same message and ignores the extra fields.
    public record TravelEvent(
            String id,
            String title,
            String description,
            BigDecimal price,
            Instant start_date,
            Instant end_date,
            String user_id,
            List<String> countries,
            List<String> media_url,
            List<String> locations,
            List<String> accommodation,
            List<String> activities,
            String transportation_details,
            Instant created_at,
            Instant updated_at) {
    }

}
