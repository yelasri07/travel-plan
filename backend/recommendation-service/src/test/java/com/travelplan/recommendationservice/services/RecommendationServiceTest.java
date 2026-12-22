package com.travelplan.recommendationservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelplan.recommendationservice.dto.EventDTO.FeedbackEvent;
import com.travelplan.recommendationservice.dto.EventDTO.TravelEvent;
import com.travelplan.recommendationservice.dto.RecommendedTravel;
import com.travelplan.recommendationservice.models.TravelNode;
import com.travelplan.recommendationservice.repository.TravelNodeRepository;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private TravelNodeRepository travelNodeRepository;

    @InjectMocks
    private RecommendationService recommendationService;

    private final Instant start = Instant.parse("2027-06-01T10:00:00Z");

    private TravelNode travel(String id) {
        return TravelNode.builder()
                .id(id)
                .title("Travel " + id)
                .price(100)
                .startDate(start.toEpochMilli())
                .endDate(start.plus(2, ChronoUnit.DAYS).toEpochMilli())
                .managerId("manager-1")
                .build();
    }

    @Test
    @DisplayName("getPriceRange should use the limits 500 and 1500")
    void getPriceRange_shouldReturnCorrectRange() {
        assertThat(recommendationService.getPriceRange(new BigDecimal("499.99"))).isEqualTo("CHEAP");
        assertThat(recommendationService.getPriceRange(new BigDecimal("500"))).isEqualTo("MEDIUM");
        assertThat(recommendationService.getPriceRange(new BigDecimal("1500"))).isEqualTo("MEDIUM");
        assertThat(recommendationService.getPriceRange(new BigDecimal("1500.01"))).isEqualTo("EXPENSIVE");
    }

    @Test
    @DisplayName("getDurationRange should use the limits 3 and 7 days, rounding days up")
    void getDurationRange_shouldReturnCorrectRange() {
        assertThat(recommendationService.getDurationRange(start, start.plus(3, ChronoUnit.DAYS))).isEqualTo("SHORT");
        // 3 days and 12 hours = 4 days, like the frontend
        assertThat(recommendationService.getDurationRange(start, start.plus(84, ChronoUnit.HOURS))).isEqualTo("MEDIUM");
        assertThat(recommendationService.getDurationRange(start, start.plus(7, ChronoUnit.DAYS))).isEqualTo("MEDIUM");
        assertThat(recommendationService.getDurationRange(start, start.plus(8, ChronoUnit.DAYS))).isEqualTo("LONG");
    }

    @Test
    @DisplayName("saveTravel should send the computed ranges and countries to the repository")
    void saveTravel_shouldSaveWithRanges() {
        // Arrange
        TravelEvent event = new TravelEvent("travel-1", "Japan trip", "desc", new BigDecimal("2000"),
                start, start.plus(10, ChronoUnit.DAYS), "manager-1", List.of("Japan"), null);

        // Act
        recommendationService.saveTravel(event);

        // Assert
        verify(travelNodeRepository).saveTravel(
                "travel-1", "Japan trip", "desc", 2000.0,
                start.toEpochMilli(), start.plus(10, ChronoUnit.DAYS).toEpochMilli(),
                "manager-1", List.of(), "EXPENSIVE", "LONG", List.of("Japan"));
    }

    @Test
    @DisplayName("saveRating should change the text rating into a number")
    void saveRating_shouldParseRating() {
        // Act
        recommendationService.saveRating(new FeedbackEvent("user-1", "travel-1", "4"));

        // Assert
        verify(travelNodeRepository).saveRating("user-1", "travel-1", 4);
    }

    @Test
    @DisplayName("getRecommendations should not ask for popular travels when the personal list is full")
    void getRecommendations_fullPersonalList_shouldNotUsePopular() {
        // Arrange
        List<TravelNode> personal = List.of(travel("1"), travel("2"), travel("3"),
                travel("4"), travel("5"), travel("6"));
        when(travelNodeRepository.findRecommendedTravels(eq("user-1"), anyLong(), eq(6))).thenReturn(personal);

        // Act
        List<RecommendedTravel> result = recommendationService.getRecommendations("user-1");

        // Assert
        assertThat(result).hasSize(6);
        verify(travelNodeRepository, never()).findPopularTravels(anyString(), anyLong(), anyInt());
    }

    @Test
    @DisplayName("getRecommendations should fill with popular travels without duplicates")
    void getRecommendations_shortPersonalList_shouldAddPopularWithoutDuplicates() {
        // Arrange
        when(travelNodeRepository.findRecommendedTravels(eq("user-1"), anyLong(), eq(6)))
                .thenReturn(List.of(travel("1"), travel("2")));
        when(travelNodeRepository.findPopularTravels(eq("user-1"), anyLong(), eq(6)))
                .thenReturn(List.of(travel("2"), travel("3")));

        // Act
        List<RecommendedTravel> result = recommendationService.getRecommendations("user-1");

        // Assert
        assertThat(result)
                .extracting(RecommendedTravel::id)
                .containsExactly("1", "2", "3");
        assertThat(result.get(0).status()).isEqualTo("UPCOMING");
    }

    @Test
    @DisplayName("deleteUser should remove the user from Neo4j")
    void deleteUser_shouldCallRepository() {
        // Act
        recommendationService.deleteUser("user-1");

        // Assert
        verify(travelNodeRepository).deleteUser("user-1");
    }
}
