package com.travelplan.searchservice.models;

import java.util.List;

// the document stored in the Elasticsearch "travels" index.
// dates are kept as ISO-8601 text so the JSON mapper never depends on date settings.
public record TravelDocument(
        String id,
        String title,
        String description,
        List<String> countries,
        List<String> locations,
        List<String> activities,
        List<String> accommodation,
        String transportation_details,
        double price,
        String start_date,
        String end_date,
        String manager_id,
        String status,
        List<String> media_url,
        String created_at,
        String updated_at,
        List<SuggestInput> suggest) {

    // Elasticsearch completion field value
    public record SuggestInput(List<String> input, int weight) {
    }

}
