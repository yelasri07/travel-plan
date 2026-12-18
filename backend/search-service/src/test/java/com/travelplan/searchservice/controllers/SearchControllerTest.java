package com.travelplan.searchservice.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.travelplan.searchservice.dto.PageResponse;
import com.travelplan.searchservice.dto.ReindexResult;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.exception.SearchUnavailableException;
import com.travelplan.searchservice.restApi.TravelClient;
import com.travelplan.searchservice.services.ReindexService;
import com.travelplan.searchservice.services.SearchService;
import com.travelplan.searchservice.services.TravelIndexManager;

// loads the full web + security setup, with the services and the travel client mocked
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
@AutoConfigureMockMvc
class SearchControllerTest {

    private static final String USER_ID = "user-1";
    private static final String READ_AUTHORITIES = "[\"TRAVEL_READ\"]";
    private static final String DELETE_AUTHORITIES = "[\"TRAVEL_DELETE\"]";
    private static final String OTHER_AUTHORITIES = "[\"BOOKING_CREATE\"]";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchService searchService;

    @MockitoBean
    private ReindexService reindexService;

    @MockitoBean
    private TravelIndexManager indexManager;

    @MockitoBean
    private TravelClient travelClient;

    private SearchTravel travel() {
        Instant start = Instant.parse("2027-06-01T10:00:00Z");
        return new SearchTravel("travel-1", "Japan trip", "desc", start, start.plusSeconds(86400),
                "Shinkansen", new BigDecimal("1500.00"), List.of(), List.of(), "manager-1",
                start, start, List.of(), "UPCOMING", List.of("Japan"), List.of("Tokyo", "Kyoto"));
    }

    @Test
    @DisplayName("search should return 401 without gateway identity headers")
    void search_withoutHeaders_shouldReturn401() throws Exception {
        mockMvc.perform(get("/search"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("search should return 403 without TRAVEL_READ authority")
    void search_withoutReadAuthority_shouldReturn403() throws Exception {
        mockMvc.perform(get("/search")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", OTHER_AUTHORITIES))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("search should pass the text and filters to the service")
    void search_withFilters_shouldReturnPage() throws Exception {
        // Arrange
        when(searchService.search(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(List.of(travel()), 0, 8, 1));

        // Act + Assert
        mockMvc.perform(get("/search")
                .param("q", "japan")
                .param("country", "Japan")
                .param("minPrice", "100")
                .param("maxPrice", "2000")
                .param("startDate", "2027-06-01")
                .param("endDate", "2027-06-30")
                .param("page", "0")
                .param("size", "8")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("travel-1"))
                .andExpect(jsonPath("$.content[0].title").value("Japan trip"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(searchService).search(
                eq("japan"),
                eq("Japan"),
                eq(new BigDecimal("100")),
                eq(new BigDecimal("2000")),
                eq(Instant.parse("2027-06-01T00:00:00Z")),
                eq(Instant.parse("2027-06-30T23:59:59.999999999Z")),
                eq(0),
                eq(8));
    }

    @Test
    @DisplayName("search should use the default paging values when not provided")
    void search_withoutPaging_shouldUseDefaults() throws Exception {
        // Arrange
        when(searchService.search(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(List.of(), 0, 8, 0));

        // Act + Assert
        mockMvc.perform(get("/search")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.empty").value(true));

        verify(searchService).search(eq(null), eq(null), eq(null), eq(null), eq(null), eq(null), eq(0), eq(8));
    }

    @Test
    @DisplayName("search should return 400 for an invalid date parameter")
    void search_withInvalidDate_shouldReturn400() throws Exception {
        mockMvc.perform(get("/search")
                .param("startDate", "not-a-date")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("search should return 503 when Elasticsearch is unavailable")
    void search_whenSearchIsUnavailable_shouldReturn503() throws Exception {
        // Arrange
        when(searchService.search(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new SearchUnavailableException("down", new RuntimeException("connection refused")));

        // Act + Assert
        mockMvc.perform(get("/search")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Search is temporarily unavailable. Please try again later."));
    }

    @Test
    @DisplayName("autocomplete should return suggestions for a TRAVEL_READ user")
    void autocomplete_withReadAuthority_shouldReturnSuggestions() throws Exception {
        // Arrange
        when(searchService.autocomplete("jap", 5)).thenReturn(List.of("Japan", "Japan trip"));

        // Act + Assert
        mockMvc.perform(get("/search/autocomplete")
                .param("q", "jap")
                .param("limit", "5")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Japan"))
                .andExpect(jsonPath("$[1]").value("Japan trip"));
    }

    @Test
    @DisplayName("reindex should be forbidden for a user with only TRAVEL_READ")
    void reindex_withoutAdminAuthority_shouldReturn403() throws Exception {
        mockMvc.perform(post("/search/reindex")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", READ_AUTHORITIES))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("reindex should be allowed for an admin (TRAVEL_DELETE)")
    void reindex_withAdminAuthority_shouldReturnResult() throws Exception {
        // Arrange
        when(reindexService.reindexAll()).thenReturn(new ReindexResult(3, 1));

        // Act + Assert
        mockMvc.perform(post("/search/reindex")
                .header("X-USER-ID", USER_ID)
                .header("X-USER-AUTHORITIES", DELETE_AUTHORITIES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indexed").value(3))
                .andExpect(jsonPath("$.pages").value(1));
    }

}
