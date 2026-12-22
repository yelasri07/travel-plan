package com.travel_plan.booking_service.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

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

    public List<Booking> getMyBookings(final String userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Booking> getTravelSubscribers(final String travelId, final String userId, final boolean isAdmin) {
        verifyTravelAccess(travelId, userId, isAdmin);
        return bookingRepository.findByTravelIdAndStatus(travelId, BookingStatus.COMPLETED);
    }

    public Map<String, Object> getTravelStats(final String travelId, final String userId, final boolean isAdmin) {
        verifyTravelAccess(travelId, userId, isAdmin);
        List<Booking> completed = bookingRepository.findByTravelIdAndStatus(travelId, BookingStatus.COMPLETED);
        List<Booking> cancelled = bookingRepository.findByTravelIdAndStatus(travelId, BookingStatus.CANCLED);
        long travelers = completed.stream().map(Booking::getUserId).distinct().count();
        return Map.of(
                "travelers", travelers,
                "completed_bookings", completed.size(),
                "cancelled_bookings", cancelled.size());
    }

    public Map<String, String> unsubscribeSubscriber(final String travelId, final String subscriberId,
            final String userId, final boolean isAdmin) {
        TravelDTO travel = verifyTravelAccess(travelId, userId, isAdmin);
        Booking booking = bookingRepository.findByTravelIdAndUserId(travelId, subscriberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking for this travel not found."));

        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subscriber is not active for this travel.");
        }

        Instant cancellationDeadline = travel.start_date().minus(3, ChronoUnit.DAYS);
        if (!Instant.now().isBefore(cancellationDeadline)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot cancel this booking less than 3 days before departure.");
        }

        booking.setStatus(BookingStatus.CANCLED);
        bookingRepository.save(booking);

        redisTemplate.delete("seat:" + travelId + ":" + travel.user_id() + ":" + subscriberId);
        bookingProducer.publishBookingRefundEvent(booking.getPaymentId());
        bookingProducer.publishRecommendationBookingCancelEvent(subscriberId, travelId);

        return Map.of("message", "Subscriber unsubscribed successfully.");
    }

    public Map<String, Object> getAdminStats() {
        List<Booking> bookings = bookingRepository.findAll();
        long completed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
        long cancelled = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCLED).count();
        long travelers = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .map(Booking::getUserId)
                .distinct()
                .count();

        Map<String, Map<String, Long>> perTravel = new LinkedHashMap<>();
        for (Booking booking : bookings) {
            Map<String, Long> counts = perTravel.computeIfAbsent(booking.getTravelId(),
                    id -> Map.of("completed", 0L, "cancelled", 0L));
            long oldCompleted = counts.get("completed");
            long oldCancelled = counts.get("cancelled");
            if (booking.getStatus() == BookingStatus.COMPLETED) {
                perTravel.put(booking.getTravelId(), Map.of("completed", oldCompleted + 1, "cancelled", oldCancelled));
            } else {
                perTravel.put(booking.getTravelId(), Map.of("completed", oldCompleted, "cancelled", oldCancelled + 1));
            }
        }

        return Map.of(
                "total_bookings", bookings.size(),
                "completed_bookings", completed,
                "cancelled_bookings", cancelled,
                "total_travelers", travelers,
                "per_travel", perTravel);
    }

    // true when the user paid for a travel that is not finished
    public boolean hasUnfinishedBookings(final String userId) {
        List<Booking> bookings = bookingRepository.findByUserIdAndStatus(userId, BookingStatus.COMPLETED);

        for (Booking booking : bookings) {
            try {
                TravelDTO travel = travelClient.getById(booking.getTravelId(), "");
                if (travel.end_date().isAfter(Instant.now())) {
                    return true;
                }
            } catch (ResponseStatusException e) {
                // the travel was deleted (and refunded), so we ignore this booking
                if (!e.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                    throw e;
                }
            }
        }
        return false;
    }

    // called when the account of the user is deleted
    @Transactional
    public void deleteUserBookings(final String userId) {
        bookingRepository.deleteByUserId(userId);
    }

    private TravelDTO verifyTravelAccess(final String travelId, final String userId, final boolean isAdmin) {
        TravelDTO travel = travelClient.getById(travelId, "");
        if (!isAdmin && !travel.user_id().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this travel.");
        }
        return travel;
    }

}
