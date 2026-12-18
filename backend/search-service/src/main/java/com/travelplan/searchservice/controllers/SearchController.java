package com.travelplan.searchservice.controllers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.searchservice.dto.PageResponse;
import com.travelplan.searchservice.dto.ReindexResult;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.services.ReindexService;
import com.travelplan.searchservice.services.SearchService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final ReindexService reindexService;

    @GetMapping
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public PageResponse<SearchTravel> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size) {

        Instant from = startDate == null ? null : startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = endDate == null ? null : endDate.atTime(LocalTime.MAX).toInstant(ZoneOffset.UTC);

        return searchService.search(q, country, minPrice, maxPrice, from, to, page, size);
    }

    @GetMapping("/autocomplete")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public List<String> autocomplete(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "8") int limit) {

        return searchService.autocomplete(q, limit);
    }

    // rebuilds the whole index from travel-service (admin only: TRAVEL_DELETE is only given to ADMIN)
    @PostMapping("/reindex")
    @PreAuthorize("hasAuthority('TRAVEL_DELETE')")
    public ReindexResult reindex() {
        return reindexService.reindexAll();
    }

}
