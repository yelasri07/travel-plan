package com.travelplan.travelservice.kafka;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.travelplan.travelservice.models.Activity;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Travel;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class TravelProducer {
    private static final String REFUND_TOPIC = "travel-deletion-refund-events";
    private static final String RECOMMENDATION_TRAVEL_TOPIC = "recommendation-travel-events";
    private static final String RECOMMENDATION_TRAVEL_DELETION_TOPIC = "recommendation-travel-deletion-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    public void publishRefundEvent(String event) {
        kafkaTemplate.send(
                REFUND_TOPIC,
                event);
    }

    // sends the travel to the recommendation-service and search-service (on create and update)
    public void publishRecommendationTravelEvent(Travel travel, List<Destination> destinations,
            List<Activity> activities) {
        // old destinations can have no country, so we skip them
        List<String> countries = destinations == null ? List.of()
                : destinations.stream()
                        .map(Destination::getCountry)
                        .filter(country -> country != null && !country.isBlank())
                        .distinct()
                        .toList();

        List<String> locations = destinations == null ? List.of()
                : destinations.stream()
                        .map(Destination::getLocation)
                        .filter(location -> location != null && !location.isBlank())
                        .distinct()
                        .toList();

        List<String> accommodation = destinations == null ? List.of()
                : destinations.stream()
                        .map(Destination::getAccommodation)
                        .filter(accommodationName -> accommodationName != null && !accommodationName.isBlank())
                        .distinct()
                        .toList();

        List<String> activityTitles = activities == null ? List.of()
                : activities.stream()
                        .map(Activity::getTitle)
                        .filter(title -> title != null && !title.isBlank())
                        .distinct()
                        .toList();

        Map<String, Object> event = new HashMap<>();
        event.put("id", travel.getId());
        event.put("title", travel.getTitle());
        event.put("description", travel.getDescription());
        event.put("price", travel.getPrice());
        event.put("start_date", travel.getStartDate());
        event.put("end_date", travel.getEndDate());
        event.put("user_id", travel.getUserId());
        event.put("countries", countries);
        event.put("media_url", travel.getMediaUrl());
        // extra fields used by search-service, ignored by recommendation-service
        event.put("locations", locations);
        event.put("accommodation", accommodation);
        event.put("activities", activityTitles);
        event.put("transportation_details", travel.getTransportationDetails());
        event.put("created_at", travel.getCreatedAt());
        event.put("updated_at", travel.getUpdatedAt());

        // key = travel id, so all events of one travel go to the same partition in order
        kafkaTemplate.send(
                RECOMMENDATION_TRAVEL_TOPIC,
                travel.getId(),
                jsonMapper.writeValueAsString(event));
    }

    // tells the recommendation-service and search-service to remove the travel
    public void publishRecommendationTravelDeletionEvent(String travelId) {
        kafkaTemplate.send(
                RECOMMENDATION_TRAVEL_DELETION_TOPIC,
                travelId,
                travelId);
    }

}
