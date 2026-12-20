package com.travelplan.searchservice.services;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.searchservice.dto.ReindexResult;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.dto.TravelDTO.TravelPage;
import com.travelplan.searchservice.restApi.TravelClient;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// rebuilds the Elasticsearch index from travel-service (source of truth)
@Service
@RequiredArgsConstructor
@Slf4j
public class ReindexService {

    private static final int PAGE_SIZE = 50;

    private final TravelClient travelClient;
    private final SearchService searchService;

    public ReindexResult reindexAll() {
        String requestId = UUID.randomUUID().toString();
        int page = 0;
        int pages = 0;
        long indexed = 0;

        try {
            while (true) {
                TravelPage travelPage = travelClient.getTravels(page, PAGE_SIZE, requestId);
                pages++;

                List<TravelOutput> travels = travelPage == null || travelPage.content() == null
                        ? List.of()
                        : travelPage.content();

                for (TravelOutput summary : travels) {
                    if (summary == null || summary.id() == null || summary.id().isBlank()) {
                        continue;
                    }
                    // the list endpoint does not include destinations/activities, so load the full travel
                    TravelOutput travel = travelClient.getTravel(summary.id(), requestId);
                    searchService.indexTravel(travel);
                    indexed++;
                }

                if (travelPage == null || travelPage.last() || travels.isEmpty()) {
                    break;
                }
                page++;
            }
        } catch (FeignException | ResponseStatusException e) {
            log.error("Reindex failed while calling travel-service: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "travel-service is not available for reindexing");
        }

        log.info("Reindex finished: {} travels indexed from {} pages", indexed, pages);
        return new ReindexResult(indexed, pages);
    }

}
