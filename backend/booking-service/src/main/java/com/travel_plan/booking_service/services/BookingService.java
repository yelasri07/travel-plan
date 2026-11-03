package com.travel_plan.booking_service.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travel_plan.booking_service.repository.BookingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;

    public void createBooking(final String travelId, final String userId) {
        if (bookingRepository.existsByTravelIdAndUserId(travelId, userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User has already booked this travel");
        }

        

    }

}