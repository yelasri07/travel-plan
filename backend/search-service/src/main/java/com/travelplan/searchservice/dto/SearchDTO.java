package com.travelplan.searchservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.travelplan.searchservice.dto.TravelDTO.ActivityOutput;
import com.travelplan.searchservice.dto.TravelDTO.DestinationOutput;

// the JSON shape returned by the search endpoints
public class SearchDTO {

    // same fields as travel-service TravelOutput (plus countries/locations),
    // so the frontend can reuse the travel card
    public record SearchTravel(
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
            String status,
            List<String> countries,
            List<String> locations) {
    }

}
