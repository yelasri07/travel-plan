package com.travel_plan.booking_service.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.services.BookingService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/booking")
@RequiredArgsConstructor 
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/travels/{id}")
    @PreAuthorize("hasAuthority('BOOKING_CREATE')")
    public ResponseEntity<Booking> createBooking(
            @PathVariable("id") String travelId,
            @AuthenticationPrincipal String userId) {

        Booking createdBooking = bookingService.createBooking(travelId, userId);
        return new ResponseEntity<>(createdBooking, HttpStatus.CREATED);
    }
    
    
}
