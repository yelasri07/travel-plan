package com.travel_plan.booking_service.services;

import java.time.Duration;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travel_plan.booking_service.repository.BookingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final StringRedisTemplate redisTemplate;

    public Map<String, String> createBooking(final String travelId, final String userId) {
        if (bookingRepository.existsByTravelIdAndUserId(travelId, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already booked this travel");
        }

        redisTemplate.opsForValue().set("seat:" + travelId + ":" + userId, "15.15",
                Duration.ofMinutes(30));

        return Map.of(
            "message", "User booked successfully."
        );
    }

}