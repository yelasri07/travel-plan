package com.travelplan.travelservice.controllers;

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

@RestController 
@RequestMapping("/travels")
@RequiredArgsConstructor 
public class TravelController {

    private final TravelService travelService;

    @PostMapping
    @PreAuthorize("hasAuthority('TRAVEL_CREATE')")
    public ResponseEntity<TravelOutput> create(
            @Valid @RequestBody TravelInput travelReqData, 
            @AuthenticationPrincipal String currentUserId) {
        
        TravelOutput createdTravel = travelService.createTravel(travelReqData, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdTravel);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public ResponseEntity<TravelOutput> getById(@PathVariable String id) {
        
        TravelOutput travel = travelService.getTravel(id);
        return ResponseEntity.ok(travel);
    }

}