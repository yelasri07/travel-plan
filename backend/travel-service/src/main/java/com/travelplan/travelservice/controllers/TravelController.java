package com.travelplan.travelservice.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.travelplan.travelservice.dto.TravelDTO.TravelInput;
import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
import com.travelplan.travelservice.services.TravelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/travels")
@RequiredArgsConstructor
@Slf4j
public class TravelController {

    private final TravelService travelService;

    @PostMapping
    @PreAuthorize("hasAuthority('TRAVEL_CREATE')")
    public ResponseEntity<TravelOutput> create(
            @Valid @RequestBody TravelInput travelReqData,
            @AuthenticationPrincipal String currentUserId,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Create travel started", requestId);
        TravelOutput createdTravel = travelService.createTravel(travelReqData, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdTravel);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public ResponseEntity<Page<TravelOutput>> getTravels(@PageableDefault(page = 0, size = 10) Pageable pageable,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Read travels started", requestId);
        return ResponseEntity.ok(this.travelService.getTravels(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public ResponseEntity<TravelOutput> getById(@PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Read travel started", requestId);
        TravelOutput travel = travelService.getTravel(id);
        return ResponseEntity.ok(travel);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('TRAVEL_UPDATE') or @travelService.getTravelById(#id).getUserId().equals(principal)")
    public ResponseEntity<TravelOutput> update(
            @PathVariable String id,
            @Valid @RequestBody TravelInput travelReqData,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Update travel started", requestId);
        TravelOutput updatedTravel = travelService.updateTravel(id, travelReqData);
        return ResponseEntity.ok(updatedTravel);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@travelService.getTravelById(#id).getUserId().equals(principal) or hasAuthority('TRAVEL_DELETE')")
    public ResponseEntity<Void> delete(@PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Delete travel started", requestId);
        travelService.deleteTravel(id);
        return ResponseEntity.noContent().build();
    }

}
