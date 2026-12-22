package com.travelplan.travelservice.controllers;

import java.util.List;
import java.util.Map;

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
import com.travelplan.travelservice.services.InternalAuthValidationService;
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
    private final InternalAuthValidationService internalAuthValidationService;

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

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public ResponseEntity<Page<TravelOutput>> getUserTravels(@PageableDefault(page = 0, size = 10) Pageable pageable,
            @PathVariable("id") String userId) {

        return ResponseEntity.ok(this.travelService.getUserTravels(pageable, userId));
    }

    // used by user-service before it deletes an account
    @GetMapping("/users/{id}/unfinished")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public boolean hasUnfinishedTravels(@PathVariable("id") String userId) {
        return this.travelService.hasUnfinishedTravels(userId);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public Map<String, Object> getStats() {
        return this.travelService.getStats();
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

    @PostMapping("/{id}/reserve")
    @PreAuthorize("hasAuthority('BOOKING_CREATE')")
    public Map<String, String> verifyAndReserveTravel(@PathVariable String id,
            @RequestHeader("X-Internal-Secret") String secretHeader) {
        internalAuthValidationService.verifyInernalAuth(secretHeader);
        return this.travelService.verifyAndReserveTravel(id);
    }

    @PostMapping("/by-ids")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public List<String> getTravelByIds(
            @RequestBody List<String> ids,
            @RequestHeader("X-Internal-Secret") String secretHeader) {

        internalAuthValidationService.verifyInernalAuth(secretHeader);
        return travelService.getTravelByIds(ids);
    }

}
