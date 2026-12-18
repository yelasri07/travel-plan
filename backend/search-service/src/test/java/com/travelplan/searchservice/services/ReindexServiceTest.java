package com.travelplan.searchservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.searchservice.dto.ReindexResult;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.dto.TravelDTO.TravelPage;
import com.travelplan.searchservice.restApi.TravelClient;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
class ReindexServiceTest {

    @Mock
    private TravelClient travelClient;

    @Mock
    private SearchService searchService;

    @InjectMocks
    private ReindexService reindexService;

    private TravelOutput travel(String id) {
        Instant start = Instant.parse("2027-06-01T10:00:00Z");
        return new TravelOutput(id, "Trip " + id, "desc", start, start.plusSeconds(86400), "Train",
                new BigDecimal("500.00"), List.of(), List.of(), "manager-1", start, start,
                List.of(), "UPCOMING");
    }

    @Test
    @DisplayName("reindexAll should load every page and index the full travel of each row")
    void reindexAll_shouldIndexAllTravels() {
        // Arrange
        TravelOutput first = travel("1");
        TravelOutput second = travel("2");
        when(travelClient.getTravels(eq(0), anyInt(), anyString()))
                .thenReturn(new TravelPage(List.of(first), false, 0, 2, 2));
        when(travelClient.getTravels(eq(1), anyInt(), anyString()))
                .thenReturn(new TravelPage(List.of(second), true, 1, 2, 2));
        when(travelClient.getTravel(eq("1"), anyString())).thenReturn(first);
        when(travelClient.getTravel(eq("2"), anyString())).thenReturn(second);

        // Act
        ReindexResult result = reindexService.reindexAll();

        // Assert
        assertThat(result.indexed()).isEqualTo(2);
        assertThat(result.pages()).isEqualTo(2);
        verify(searchService).indexTravel(first);
        verify(searchService).indexTravel(second);
    }

    @Test
    @DisplayName("reindexAll should handle an empty travel list")
    void reindexAll_withoutTravels_shouldReturnZero() {
        // Arrange
        when(travelClient.getTravels(eq(0), anyInt(), anyString()))
                .thenReturn(new TravelPage(List.of(), true, 0, 0, 0));

        // Act
        ReindexResult result = reindexService.reindexAll();

        // Assert
        assertThat(result.indexed()).isZero();
        assertThat(result.pages()).isEqualTo(1);
        verifyNoInteractions(searchService);
    }

    @Test
    @DisplayName("reindexAll should return 503 when travel-service answers with an error")
    void reindexAll_whenTravelServiceReturnsError_shouldReturn503() {
        // Arrange
        when(travelClient.getTravels(anyInt(), anyInt(), anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "boom"));

        // Act + Assert
        assertThatThrownBy(() -> reindexService.reindexAll())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    @DisplayName("reindexAll should return 503 when travel-service cannot be reached")
    void reindexAll_whenTravelServiceFails_shouldReturn503() {
        // Arrange
        when(travelClient.getTravels(anyInt(), anyInt(), anyString()))
                .thenThrow(mock(FeignException.class));

        // Act + Assert
        assertThatThrownBy(() -> reindexService.reindexAll())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

}
