package com.travelplan.recommendationservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// the JSON messages this service reads from Kafka
public class EventDTO {

    // sent by travel-service when a travel is created or updated
    public record TravelEvent(
        String id,
        String title,
        String description,
        BigDecimal price,
        Instant start_date,
        Instant end_date,
        String user_id,
        List<String> countries,
        List<String> media_url
    ) {}

    // sent by booking-service when a booking is completed or canceled
    public record BookingEvent(
        String user_id,
        String travel_id
    ) {}

    // sent by feedback-service (rating is a text like "4")
    public record FeedbackEvent(
        String user_id,
        String travel_id,
        String rating
    ) {}

}
