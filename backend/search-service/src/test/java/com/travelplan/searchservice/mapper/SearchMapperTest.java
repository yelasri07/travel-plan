package com.travelplan.searchservice.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.dto.TravelDTO.ActivityOutput;
import com.travelplan.searchservice.dto.TravelDTO.DestinationOutput;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.models.TravelDocument;
import com.travelplan.searchservice.models.TravelDocument.SuggestInput;

class SearchMapperTest {

    private final Instant start = Instant.parse("2027-06-01T10:00:00Z");
    private final Instant end = Instant.parse("2027-06-10T10:00:00Z");

    private TravelEvent event() {
        return new TravelEvent(
                "travel-1", "Japan trip", "Temples and sushi", new BigDecimal("1500.00"),
                start, end, "manager-1",
                List.of("Japan", "Japan", " "),
                List.of("https://img/1.jpg"),
                Arrays.asList("Tokyo", "Kyoto", "Tokyo", null),
                List.of("Ryokan", ""),
                List.of("Tea ceremony", "Tea ceremony"),
                "Shinkansen", start.minusSeconds(3600), start.minusSeconds(60));
    }

    @Test
    @DisplayName("fromEvent should map the event and clean duplicate/blank values")
    void fromEvent_shouldMapAndCleanValues() {
        // Act
        TravelDocument doc = SearchMapper.fromEvent(event());

        // Assert
        assertThat(doc.id()).isEqualTo("travel-1");
        assertThat(doc.title()).isEqualTo("Japan trip");
        assertThat(doc.description()).isEqualTo("Temples and sushi");
        assertThat(doc.countries()).containsExactly("Japan");
        assertThat(doc.locations()).containsExactly("Tokyo", "Kyoto");
        assertThat(doc.accommodation()).containsExactly("Ryokan");
        assertThat(doc.activities()).containsExactly("Tea ceremony");
        assertThat(doc.transportation_details()).isEqualTo("Shinkansen");
        assertThat(doc.price()).isEqualTo(1500.0);
        assertThat(doc.start_date()).isEqualTo("2027-06-01T10:00:00Z");
        assertThat(doc.end_date()).isEqualTo("2027-06-10T10:00:00Z");
        assertThat(doc.manager_id()).isEqualTo("manager-1");
        assertThat(doc.media_url()).containsExactly("https://img/1.jpg");
        assertThat(doc.created_at()).isEqualTo(start.minusSeconds(3600).toString());
        assertThat(doc.updated_at()).isEqualTo(start.minusSeconds(60).toString());
    }

    @Test
    @DisplayName("fromEvent should build weighted completion suggestions")
    void fromEvent_shouldBuildSuggestions() {
        // Act
        TravelDocument doc = SearchMapper.fromEvent(event());

        // Assert
        assertThat(doc.suggest()).containsExactly(
                new SuggestInput(List.of("Japan trip"), 10),
                new SuggestInput(List.of("Tokyo", "Kyoto"), 5),
                new SuggestInput(List.of("Japan"), 5),
                new SuggestInput(List.of("Tea ceremony"), 2));
    }

    @Test
    @DisplayName("fromEvent should accept null lists and price")
    void fromEvent_shouldAcceptNullValues() {
        // Arrange
        TravelEvent event = new TravelEvent("travel-2", "Empty", null, null,
                null, null, "manager-1", null, null, null, null, null, null, null, null);

        // Act
        TravelDocument doc = SearchMapper.fromEvent(event);

        // Assert
        assertThat(doc.countries()).isEmpty();
        assertThat(doc.locations()).isEmpty();
        assertThat(doc.activities()).isEmpty();
        assertThat(doc.accommodation()).isEmpty();
        assertThat(doc.media_url()).isEmpty();
        assertThat(doc.price()).isZero();
        assertThat(doc.start_date()).isNull();
        assertThat(doc.status()).isEqualTo("UPCOMING");
        assertThat(doc.suggest()).containsExactly(new SuggestInput(List.of("Empty"), 10));
    }

    @Test
    @DisplayName("fromTravel should flatten destinations and activities for reindexing")
    void fromTravel_shouldMapDestinationsAndActivities() {
        // Arrange
        TravelOutput travel = new TravelOutput(
                "travel-3", "Italy trip", "Pasta", start, end, "Train", new BigDecimal("800.00"),
                List.of(
                        new DestinationOutput("d1", "Rome", "Italy", "Colosseum", "Hotel"),
                        new DestinationOutput("d2", "Venice", "Italy", "Canals", "B&B")),
                List.of(new ActivityOutput("a1", "Gondola ride", "On the canal")),
                "manager-2", start.minusSeconds(3600), start.minusSeconds(60),
                List.of("https://img/2.jpg"), "UPCOMING");

        // Act
        TravelDocument doc = SearchMapper.fromTravel(travel);

        // Assert
        assertThat(doc.id()).isEqualTo("travel-3");
        assertThat(doc.countries()).containsExactly("Italy");
        assertThat(doc.locations()).containsExactly("Rome", "Venice");
        assertThat(doc.accommodation()).containsExactly("Hotel", "B&B");
        assertThat(doc.activities()).containsExactly("Gondola ride");
        assertThat(doc.manager_id()).isEqualTo("manager-2");
        assertThat(doc.price()).isEqualTo(800.0);
    }

    @Test
    @DisplayName("toSearchTravel should return the travel shape expected by the frontend")
    void toSearchTravel_shouldMapDocumentToResponse() {
        // Arrange
        TravelDocument doc = SearchMapper.fromEvent(event());

        // Act
        SearchTravel travel = SearchMapper.toSearchTravel(doc, start.minusSeconds(10));

        // Assert
        assertThat(travel.id()).isEqualTo("travel-1");
        assertThat(travel.title()).isEqualTo("Japan trip");
        assertThat(travel.start_date()).isEqualTo(start);
        assertThat(travel.end_date()).isEqualTo(end);
        assertThat(travel.price()).isEqualByComparingTo("1500.00");
        assertThat(travel.price().scale()).isEqualTo(2);
        assertThat(travel.user_id()).isEqualTo("manager-1");
        assertThat(travel.status()).isEqualTo("UPCOMING");
        assertThat(travel.countries()).containsExactly("Japan");
        assertThat(travel.locations()).containsExactly("Tokyo", "Kyoto");
        assertThat(travel.destinations()).isEmpty();
        assertThat(travel.activities()).isEmpty();
        assertThat(travel.media_url()).containsExactly("https://img/1.jpg");
        assertThat(travel.created_at()).isEqualTo(start.minusSeconds(3600));
        assertThat(travel.updated_at()).isEqualTo(start.minusSeconds(60));
    }

    @Test
    @DisplayName("toSearchTravel should mark a travel that already started as COMPLETED")
    void toSearchTravel_shouldComputeStatusFromStartDate() {
        // Arrange
        TravelDocument doc = SearchMapper.fromEvent(event());

        // Act
        SearchTravel travel = SearchMapper.toSearchTravel(doc, start.plusSeconds(1));

        // Assert
        assertThat(travel.status()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("toSearchTravel should tolerate a document with bad or missing values")
    void toSearchTravel_shouldTolerateMissingValues() {
        // Arrange
        TravelDocument doc = new TravelDocument("travel-4", "No dates", null,
                null, null, null, null, null, 0.0, "not-a-date", null, null, null, null, null, null, null);

        // Act
        SearchTravel travel = SearchMapper.toSearchTravel(doc, Instant.now());

        // Assert
        assertThat(travel.start_date()).isNull();
        assertThat(travel.status()).isEqualTo("UPCOMING");
        assertThat(travel.countries()).isEmpty();
        assertThat(travel.locations()).isEmpty();
        assertThat(travel.media_url()).isEmpty();
        assertThat(travel.price()).isEqualByComparingTo("0.00");
    }

}
