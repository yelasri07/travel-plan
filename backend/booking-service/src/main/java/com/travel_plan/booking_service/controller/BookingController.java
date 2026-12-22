package com.travel_plan.booking_service.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travel_plan.booking_service.services.BookingService;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.travel_plan.booking_service.models.Booking;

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

    @GetMapping("/{travelId}/subscribers")
    public List<Booking> getSubscribers(@PathVariable String travelId,
            @AuthenticationPrincipal String userId,
            Authentication authentication) {

        return bookingService.getTravelSubscribers(travelId, userId, isAdmin(authentication));
    }

    @PostMapping("/{travelId}/subscribers/{subscriberId}/unsubscribe")
    public Map<String, String> unsubscribe(@PathVariable String travelId,
            @PathVariable String subscriberId,
            @AuthenticationPrincipal String userId,
            Authentication authentication) {

        return bookingService.unsubscribeSubscriber(travelId, subscriberId, userId, isAdmin(authentication));
    }

    @GetMapping("/{travelId}/stats")
    public Map<String, Object> getTravelStats(@PathVariable String travelId,
            @AuthenticationPrincipal String userId,
            Authentication authentication) {

        return bookingService.getTravelStats(travelId, userId, isAdmin(authentication));
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

}
