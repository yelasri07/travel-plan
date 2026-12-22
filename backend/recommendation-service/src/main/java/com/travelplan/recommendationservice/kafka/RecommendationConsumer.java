package com.travelplan.recommendationservice.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travelplan.recommendationservice.dto.EventDTO.BookingEvent;
import com.travelplan.recommendationservice.dto.EventDTO.FeedbackEvent;
import com.travelplan.recommendationservice.dto.EventDTO.TravelEvent;
import com.travelplan.recommendationservice.services.RecommendationService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

// reads events from the other services and saves them in Neo4j
@Component
@RequiredArgsConstructor
public class RecommendationConsumer {

    private final RecommendationService recommendationService;
    private final JsonMapper jsonMapper;

    // message = the user id (sent by user-service)
    @KafkaListener(topics = "recommendation-user-creation-events", groupId = "recommendationGroup")
    public void consumeUserCreation(String userId) {
        recommendationService.saveUser(userId);
    }

    // message = the user id (sent by user-service when an account is deleted)
    @KafkaListener(topics = "user-deletion-events", groupId = "recommendationGroup")
    public void consumeUserDeletion(String userId) {
        recommendationService.deleteUser(userId);
    }

    // message = travel JSON (sent by travel-service on create and update)
    @KafkaListener(topics = "recommendation-travel-events", groupId = "recommendationGroup")
    public void consumeTravel(String message) {
        TravelEvent event = jsonMapper.readValue(message, TravelEvent.class);
        recommendationService.saveTravel(event);
    }

    // message = the travel id (sent by travel-service on delete)
    @KafkaListener(topics = "recommendation-travel-deletion-events", groupId = "recommendationGroup")
    public void consumeTravelDeletion(String travelId) {
        recommendationService.deleteTravel(travelId);
    }

    // message = {"user_id": "...", "travel_id": "..."} (sent by booking-service after payment)
    @KafkaListener(topics = "recommendation-booking-events", groupId = "recommendationGroup")
    public void consumeBooking(String message) {
        BookingEvent event = jsonMapper.readValue(message, BookingEvent.class);
        recommendationService.saveBooking(event);
    }

    // message = {"user_id": "...", "travel_id": "..."} (sent by booking-service on cancel)
    @KafkaListener(topics = "recommendation-booking-cancel-events", groupId = "recommendationGroup")
    public void consumeBookingCancel(String message) {
        BookingEvent event = jsonMapper.readValue(message, BookingEvent.class);
        recommendationService.deleteBooking(event);
    }

    // message = {"user_id": "...", "travel_id": "...", "rating": "4"} (sent by feedback-service)
    @KafkaListener(topics = "recommendation-feedback-events", groupId = "recommendationGroup")
    public void consumeFeedback(String message) {
        FeedbackEvent event = jsonMapper.readValue(message, FeedbackEvent.class);
        recommendationService.saveRating(event);
    }

}
