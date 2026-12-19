package com.travelplan.searchservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// the JSON shapes returned by travel-service (used by the reindex endpoint)
public class TravelDTO {

    public record TravelOutput(
            String id,
            String title,
            String description,
            Instant start_date,
            Instant end_date,
            String transportation_details,
            BigDecimal price,
            List<DestinationOutput> destinations,
            List<ActivityOutput> activities,
            String user_id,
            Instant created_at,
            Instant updated_at,
            List<String> media_url,
            String status) {
    }

    public record DestinationOutput(
            String id,
            String location,
            String country,
            String description,
            String accommodation) {
    }

    public record ActivityOutput(
            String id,
            String title,
            String description) {
    }

    // only the fields we need from Spring's Page JSON
    public record TravelPage(
            List<TravelOutput> content,
            boolean last,
            int number,
            int totalPages,
            long totalElements) {
    }

}
