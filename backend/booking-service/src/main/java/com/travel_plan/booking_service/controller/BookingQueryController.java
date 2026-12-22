package com.travel_plan.booking_service.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.services.BookingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/booking")
@RequiredArgsConstructor
public class BookingQueryController {

    private final BookingService bookingService;

    @GetMapping("/me")
    public List<Booking> getMyBookings(@AuthenticationPrincipal String userId) {
        return bookingService.getMyBookings(userId);
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasAuthority('BOOKING_READ')")
    public Map<String, Object> getAdminStats() {
        return bookingService.getAdminStats();
    }

    // used by user-service before it deletes an account
    @GetMapping("/users/{userId}/unfinished")
    @PreAuthorize("#userId.equals(principal) or hasAuthority('BOOKING_READ')")
    public boolean hasUnfinishedBookings(@PathVariable String userId) {
        return bookingService.hasUnfinishedBookings(userId);
    }

}
