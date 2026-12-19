package com.travelplan.searchservice.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.services.SearchService;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class SearchConsumerTest {

    @Mock
    private SearchService searchService;

    @InjectMocks
    private SearchConsumer searchConsumer;

    @BeforeEach
    void setUp() {
        // same mapper Spring Boot auto-configures (Jackson 3, java.time supported)
        searchConsumer = new SearchConsumer(searchService, JsonMapper.builder().build());
    }

    @Test
    @DisplayName("consumeTravel should parse the enriched travel event and index it")
    void consumeTravel_shouldIndexTravelEvent() {
        // Arrange
        String message = """
                {
                  "id": "travel-1",
                  "title": "Japan trip",
                  "description": "Temples and sushi",
                  "price": 1500.00,
                  "start_date": "2027-06-01T10:00:00Z",
                  "end_date": "2027-06-10T10:00:00Z",
                  "user_id": "manager-1",
                  "countries": ["Japan"],
                  "media_url": ["https://img/1.jpg"],
                  "locations": ["Tokyo", "Kyoto"],
                  "accommodation": ["Ryokan"],
                  "activities": ["Tea ceremony"],
                  "transportation_details": "Shinkansen",
                  "created_at": "2026-12-18T10:00:00Z",
                  "updated_at": "2026-12-18T10:05:00Z"
                }
                """;

        // Act
        searchConsumer.consumeTravel(message);

        // Assert
        ArgumentCaptor<TravelEvent> captor = ArgumentCaptor.forClass(TravelEvent.class);
        verify(searchService).indexTravel(captor.capture());
        TravelEvent event = captor.getValue();

        assertThat(event.id()).isEqualTo("travel-1");
        assertThat(event.title()).isEqualTo("Japan trip");
        assertThat(event.price()).isEqualByComparingTo("1500.00");
        assertThat(event.start_date()).isEqualTo("2027-06-01T10:00:00Z");
        assertThat(event.countries()).containsExactly("Japan");
        assertThat(event.locations()).containsExactly("Tokyo", "Kyoto");
        assertThat(event.activities()).containsExactly("Tea ceremony");
        assertThat(event.accommodation()).containsExactly("Ryokan");
        assertThat(event.transportation_details()).isEqualTo("Shinkansen");
    }

    @Test
    @DisplayName("consumeTravel should skip an invalid message without failing")
    void consumeTravel_withInvalidJson_shouldSkip() {
        // Act
        searchConsumer.consumeTravel("not json");

        // Assert
        verify(searchService, never()).indexTravel(any(TravelEvent.class));
    }

    @Test
    @DisplayName("consumeTravelDeletion should delete the travel from the index")
    void consumeTravelDeletion_shouldDeleteTravel() {
        // Act
        searchConsumer.consumeTravelDeletion("travel-1");

        // Assert
        verify(searchService).deleteTravel("travel-1");
    }

}
