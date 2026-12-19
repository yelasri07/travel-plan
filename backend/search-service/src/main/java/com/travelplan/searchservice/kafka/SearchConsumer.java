package com.travelplan.searchservice.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.services.SearchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

// reads travel events from Kafka and keeps the Elasticsearch index in sync
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchConsumer {

    private final SearchService searchService;
    private final JsonMapper jsonMapper;

    // message = travel JSON (sent by travel-service on create and update)
    @KafkaListener(topics = "recommendation-travel-events", groupId = "searchGroup")
    public void consumeTravel(String message) {
        TravelEvent event;
        try {
            event = jsonMapper.readValue(message, TravelEvent.class);
        } catch (Exception e) {
            // bad message: log it and skip it, retrying would never work
            log.error("Skipping invalid travel event: {}", e.getMessage());
            return;
        }
        searchService.indexTravel(event);
    }

    // message = the travel id (sent by travel-service on delete)
    @KafkaListener(topics = "recommendation-travel-deletion-events", groupId = "searchGroup")
    public void consumeTravelDeletion(String travelId) {
        searchService.deleteTravel(travelId);
    }

}
