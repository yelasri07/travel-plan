package com.travel_plan.booking_service.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travel_plan.booking_service.services.BookingService;

import lombok.RequiredArgsConstructor;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/booking/travels")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOKING_CREATE')")
    public ResponseEntity<Map<String, String>> createTempBooking(
            @PathVariable("id") String travelId,
            @AuthenticationPrincipal String userId) {

        Map<String, String> createdBooking = bookingService.createTempBooking(travelId, userId);
        return new ResponseEntity<>(createdBooking, HttpStatus.CREATED);
    }

    @PostMapping("/{id}/check")
    public Map<String, String> checkUserBooking(@PathVariable("id") String travelId,
            @AuthenticationPrincipal String userId) {

        return bookingService.checkUserBooking(travelId, userId);
    }

    @PostMapping("/{travelId}/cancel")
    public Map<String, String>  cancel(@PathVariable String travelId,
            @AuthenticationPrincipal String userId) {

        return bookingService.cancelBooking(travelId, userId);
    }

}
