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

    // @GetMapping("/{id}")
    // public ResponseEntity<TravelOutput> getById(
    //         @PathVariable Long id, 
    //         @AuthenticationPrincipal String currentUserId) {
        
    //     TravelOutput travel = travelService.getTravelById(id, currentUserId);
    //     return ResponseEntity.ok(travel);
    // }

    // @PutMapping("/{id}")
    // public ResponseEntity<TravelOutput> update(
    //         @PathVariable Long id,
    //         @Valid @RequestBody TravelInput travelReqData, 
    //         @AuthenticationPrincipal String currentUserId) {
        
    //     TravelOutput updatedTravel = travelService.updateTravel(id, travelReqData, currentUserId);
    //     return ResponseEntity.ok(updatedTravel);
    // }

    // @DeleteMapping("/{id}")
    // public ResponseEntity<Void> delete(
    //         @PathVariable Long id, 
    //         @AuthenticationPrincipal String currentUserId) {
        
    //     travelService.deleteTravel(id, currentUserId);
    //     return ResponseEntity.noContent().build();
    // }
}