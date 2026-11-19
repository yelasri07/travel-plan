package com.travel_plan.booking_service.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.repository.BookingRepository;
import com.travel_plan.booking_service.restApi.TravelClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final StringRedisTemplate redisTemplate;
    private final TravelClient travelClient;

    public Map<String, String> createTempBooking(final String travelId, final String userId) {
        String keyFormat = checkUserBooking(travelId, userId);

        Map<String, String> travelRes;
        try {
            travelRes = travelClient.verifyAndReserveTravel(travelId);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().equals(HttpStatus.CONFLICT)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No available seats for this travel");
            } else if (e.getStatusCode().equals(HttpStatus.BAD_REQUEST)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Reservations are closed 24 hours before departure");
            } else if (e.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Whoops! travel not found.");
            }

            throw e;
        } catch (Exception e) {
            throw e;
        }

        redisTemplate.opsForValue().set(keyFormat, travelRes.get("travel_price"),
                Duration.ofMinutes(15));

        return Map.of(
                "message", "User booked successfully.",
                "travel_id", travelRes.get("travel_id"));
    }

    public String checkUserBooking(final String travelId, final String userId) {
        String keyFormat = "seat:" + travelId + ":" + userId;

        if (bookingRepository.existsByTravelIdAndUserId(travelId, userId)
                || redisTemplate.opsForValue().get(keyFormat) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already booked this travel");
        }

        return keyFormat;
    }

    public void createCompletedBooking(Map<String, String> input) {
        Booking book = Booking.builder()
                .price(new BigDecimal(input.get("price")))
                .travelId(input.get("travel_id"))
                .userId(input.get("user_id"))
                .paymentId(input.get("payment_id"))
                .build();

        bookingRepository.save(book);
    }

}
