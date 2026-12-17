package com.travel_plan.booking_service.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travel_plan.booking_service.dto.TravelDTO;
import com.travel_plan.booking_service.kafka.BookingProducer;
import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.models.enums.BookingStatus;
import com.travel_plan.booking_service.repository.BookingRepository;
import com.travel_plan.booking_service.restApi.TravelClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final StringRedisTemplate redisTemplate;
    private final TravelClient travelClient;
    private final BookingProducer bookingProducer;

    public Map<String, String> createTempBooking(final String travelId, final String userId) {
        String bookingStatus = checkUserBooking(travelId, userId).get("status");
        if (!bookingStatus.equals("")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already booked this trip.");
        }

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

        String managerId = travelRes.get("travel_user_id");
        if (userId.equals(managerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot book your own travel.");
        }

        String keyFormat = "seat:" + travelId + ":" + managerId + ":" + userId;
        redisTemplate.opsForValue().set(keyFormat, travelRes.get("travel_price"),
                Duration.ofMinutes(15));

        return Map.of(
                "message", "User booked successfully.",
                "travel_id", travelRes.get("travel_id"));
    }

    public Map<String, String> checkUserBooking(final String travelId, final String userId) {
        String status = "";

        if (bookingRepository.existsByTravelIdAndUserIdAndStatus(travelId, userId, BookingStatus.COMPLETED)) {
            status = "COMPLETED";
        } else {
            String pattern = "seat:" + travelId + ":*:" + userId;

            ScanOptions options = ScanOptions.scanOptions()
                    .match(pattern)
                    .count(100)
                    .build();

            try (Cursor<String> cursor = redisTemplate.scan(options)) {
                if (cursor.hasNext()) {
                    status = "PENDING";
                }
            }
        }

        return Map.of(
                "status", status);
    }

    public void createCompletedBooking(Map<String, String> input) {
        Optional<Booking> existsBooking = bookingRepository.findByTravelIdAndUserId(input.get("travel_id"),
                input.get("user_id"));

        if (existsBooking.isPresent() && existsBooking.get().getStatus().equals(BookingStatus.CANCLED)) {
            bookingRepository.delete(existsBooking.get());
        }

        Booking book = Booking.builder()
                .price(new BigDecimal(input.get("price")))
                .travelId(input.get("travel_id"))
                .userId(input.get("user_id"))
                .paymentId(input.get("payment_id"))
                .status(BookingStatus.COMPLETED)
                .build();

        bookingRepository.save(book);

        bookingProducer.publishRecommendationBookingEvent(book.getUserId(), book.getTravelId());
    }

    public Map<String, String> cancelBooking(final String travelId, final String userId) {
        Booking booking = bookingRepository.findByTravelIdAndUserId(travelId, userId)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking for this travel not found."));

        TravelDTO travel = travelClient.getById(booking.getTravelId(), "");

        Instant cancellationDeadline = travel.start_date()
                .minus(3, ChronoUnit.DAYS);

        if (!Instant.now().isBefore(cancellationDeadline)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot cancel this booking less than 3 days before departure.");
        }

        booking.setStatus(BookingStatus.CANCLED);
        bookingRepository.save(booking);

        String redisKey = "seat:"
                + travelId + ":"
                + travel.user_id() + ":"
                + userId;

        redisTemplate.delete(redisKey);

        bookingProducer.publishBookingRefundEvent(booking.getPaymentId());
        bookingProducer.publishRecommendationBookingCancelEvent(userId, travelId);

        return Map.of(
                "message", "Booking cancled successfully.");
    }

}
