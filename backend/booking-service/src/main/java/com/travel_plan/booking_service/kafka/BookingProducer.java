package com.travel_plan.booking_service.kafka;

import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class BookingProducer {

    private static final String REFUND_TOPIC = "user-cancelation-refund-events";
    private static final String RECOMMENDATION_BOOKING_TOPIC = "recommendation-booking-events";
    private static final String RECOMMENDATION_BOOKING_CANCEL_TOPIC = "recommendation-booking-cancel-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    public void publishBookingRefundEvent(final String paymentId) {
        kafkaTemplate.send(
                REFUND_TOPIC,
                paymentId);
    }

    // tells the recommendation-service that the user booked (and paid) this travel
    public void publishRecommendationBookingEvent(final String userId, final String travelId) {
        Map<String, String> event = Map.of("user_id", userId, "travel_id", travelId);
        kafkaTemplate.send(
                RECOMMENDATION_BOOKING_TOPIC,
                jsonMapper.writeValueAsString(event));
    }

    // tells the recommendation-service that the user canceled this booking
    public void publishRecommendationBookingCancelEvent(final String userId, final String travelId) {
        Map<String, String> event = Map.of("user_id", userId, "travel_id", travelId);
        kafkaTemplate.send(
                RECOMMENDATION_BOOKING_CANCEL_TOPIC,
                jsonMapper.writeValueAsString(event));
    }

}
