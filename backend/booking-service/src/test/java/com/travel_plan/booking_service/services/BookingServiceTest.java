package com.travel_plan.booking_service.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.travel_plan.booking_service.dto.TravelDTO;
import com.travel_plan.booking_service.kafka.BookingProducer;
import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.models.enums.BookingStatus;
import com.travel_plan.booking_service.repository.BookingRepository;
import com.travel_plan.booking_service.restApi.TravelClient;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private TravelClient travelClient;

    @Mock
    private BookingProducer bookingProducer;

    // the result of a Redis "scan" (the list of keys found)
    @Mock
    private Cursor<String> cursor;

    // used to save a value in Redis (redisTemplate.opsForValue())
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private BookingService bookingService;

    // ---------------------------------------------------------------
    // checkUserBooking
    // ---------------------------------------------------------------

    @Test
    @DisplayName("checkUserBooking should return COMPLETED when the booking is saved in the database")
    void checkUserBooking_completedInDatabase_shouldReturnCompleted() {
        // Arrange
        when(bookingRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", BookingStatus.COMPLETED))
                .thenReturn(true);

        // Act
        Map<String, String> result = bookingService.checkUserBooking("travel-1", "user-1");

        // Assert
        assertThat(result.get("status")).isEqualTo("COMPLETED");
        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("checkUserBooking should return PENDING when a seat is reserved in Redis")
    void checkUserBooking_seatInRedis_shouldReturnPending() {
        // Arrange
        when(bookingRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", BookingStatus.COMPLETED))
                .thenReturn(false);
        when(redisTemplate.scan(any())).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true);

        // Act
        Map<String, String> result = bookingService.checkUserBooking("travel-1", "user-1");

        // Assert
        assertThat(result.get("status")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("checkUserBooking should return an empty status when the user did not book")
    void checkUserBooking_notBooked_shouldReturnEmptyStatus() {
        // Arrange
        when(bookingRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", BookingStatus.COMPLETED))
                .thenReturn(false);
        when(redisTemplate.scan(any())).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(false);

        // Act
        Map<String, String> result = bookingService.checkUserBooking("travel-1", "user-1");

        // Assert
        assertThat(result.get("status")).isEqualTo("");
    }

    // ---------------------------------------------------------------
    // createTempBooking
    // ---------------------------------------------------------------

    // the answer of travel-service when the seat is free
    private Map<String, String> travelAnswer(String managerId) {
        return Map.of(
                "message", "Travel seat reserved successfully",
                "travel_id", "travel-1",
                "travel_user_id", managerId,
                "travel_price", "500");
    }

    // the user has no booking yet (not in the database, not in Redis)
    private void userHasNoBooking() {
        when(bookingRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", BookingStatus.COMPLETED))
                .thenReturn(false);
        when(redisTemplate.scan(any())).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(false);
    }

    @Test
    @DisplayName("createTempBooking should save the seat in Redis for 15 minutes")
    void createTempBooking_validBooking_shouldSaveSeatInRedis() {
        // Arrange
        userHasNoBooking();
        when(travelClient.verifyAndReserveTravel("travel-1")).thenReturn(travelAnswer("manager-1"));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        // Act
        Map<String, String> result = bookingService.createTempBooking("travel-1", "user-1");

        // Assert
        assertThat(result.get("travel_id")).isEqualTo("travel-1");
        verify(valueOperations).set("seat:travel-1:manager-1:user-1", "500", Duration.ofMinutes(15));
    }

    @Test
    @DisplayName("createTempBooking should throw CONFLICT when the user already booked the travel")
    void createTempBooking_alreadyBooked_shouldThrowConflict() {
        // Arrange
        when(bookingRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", BookingStatus.COMPLETED))
                .thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> bookingService.createTempBooking("travel-1", "user-1"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        verifyNoInteractions(travelClient);
    }

    @Test
    @DisplayName("createTempBooking should throw FORBIDDEN when the user books their own travel")
    void createTempBooking_ownTravel_shouldThrowForbidden() {
        // Arrange
        userHasNoBooking();
        when(travelClient.verifyAndReserveTravel("travel-1")).thenReturn(travelAnswer("user-1"));

        // Act + Assert
        assertThatThrownBy(() -> bookingService.createTempBooking("travel-1", "user-1"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    @DisplayName("createTempBooking should throw BAD_REQUEST when the reservations are closed")
    void createTempBooking_reservationsClosed_shouldThrowBadRequest() {
        // Arrange
        userHasNoBooking();
        when(travelClient.verifyAndReserveTravel("travel-1"))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));

        // Act + Assert
        assertThatThrownBy(() -> bookingService.createTempBooking("travel-1", "user-1"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(redisTemplate, never()).opsForValue();
    }

    // ---------------------------------------------------------------
    // createCompletedBooking
    // ---------------------------------------------------------------

    // the message payment-service sends after a successful payment
    private Map<String, String> paymentMessage() {
        return Map.of(
                "price", "500",
                "travel_id", "travel-1",
                "user_id", "user-1",
                "payment_id", "payment-1");
    }

    @Test
    @DisplayName("createCompletedBooking should save a COMPLETED booking and tell the recommendation-service")
    void createCompletedBooking_newBooking_shouldSaveCompletedBooking() {
        // Arrange
        when(bookingRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.empty());

        // Act
        bookingService.createCompletedBooking(paymentMessage());

        // Assert: we "catch" the booking given to save() to check its fields
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(captor.capture());
        Booking saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(BookingStatus.COMPLETED);
        assertThat(saved.getPrice()).isEqualTo(new BigDecimal("500"));
        assertThat(saved.getPaymentId()).isEqualTo("payment-1");
        verify(bookingProducer).publishRecommendationBookingEvent("user-1", "travel-1");
    }

    @Test
    @DisplayName("createCompletedBooking should delete the old canceled booking first")
    void createCompletedBooking_oldCanceledBooking_shouldDeleteIt() {
        // Arrange
        Booking oldBooking = Booking.builder()
                .travelId("travel-1")
                .userId("user-1")
                .status(BookingStatus.CANCLED)
                .build();
        when(bookingRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.of(oldBooking));

        // Act
        bookingService.createCompletedBooking(paymentMessage());

        // Assert
        verify(bookingRepository).delete(oldBooking);
        verify(bookingRepository).save(any(Booking.class));
    }

    // ---------------------------------------------------------------
    // cancelBooking
    // ---------------------------------------------------------------

    // a completed booking of user-1 for travel-1
    private Booking completedBooking() {
        return Booking.builder()
                .travelId("travel-1")
                .userId("user-1")
                .paymentId("payment-1")
                .status(BookingStatus.COMPLETED)
                .build();
    }

    // a travel of manager-1 that starts in "days" days
    private TravelDTO travelStartingIn(int days) {
        Instant startDate = Instant.now().plus(days, ChronoUnit.DAYS);
        return new TravelDTO("travel-1", new BigDecimal("500"), startDate,
                startDate.plus(5, ChronoUnit.DAYS), "manager-1");
    }

    @Test
    @DisplayName("cancelBooking should cancel the booking, free the seat and ask for a refund")
    void cancelBooking_moreThan3DaysBefore_shouldCancelBooking() {
        // Arrange
        Booking booking = completedBooking();
        when(bookingRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.of(booking));
        when(travelClient.getById("travel-1", "")).thenReturn(travelStartingIn(10));

        // Act
        bookingService.cancelBooking("travel-1", "user-1");

        // Assert
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCLED);
        verify(bookingRepository).save(booking);
        verify(redisTemplate).delete("seat:travel-1:manager-1:user-1");
        verify(bookingProducer).publishBookingRefundEvent("payment-1");
        verify(bookingProducer).publishRecommendationBookingCancelEvent("user-1", "travel-1");
    }

    @Test
    @DisplayName("cancelBooking should throw BAD_REQUEST less than 3 days before the travel")
    void cancelBooking_lessThan3DaysBefore_shouldThrowBadRequest() {
        // Arrange
        when(bookingRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.of(completedBooking()));
        when(travelClient.getById("travel-1", "")).thenReturn(travelStartingIn(2));

        // Act + Assert
        assertThatThrownBy(() -> bookingService.cancelBooking("travel-1", "user-1"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(bookingRepository, never()).save(any());
        verifyNoInteractions(bookingProducer);
    }

    @Test
    @DisplayName("cancelBooking should throw NOT_FOUND when the user has no booking")
    void cancelBooking_noBooking_shouldThrowNotFound() {
        // Arrange
        when(bookingRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> bookingService.cancelBooking("travel-1", "user-1"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        verifyNoInteractions(travelClient, bookingProducer);
    }

    // ---------------------------------------------------------------
    // account deletion
    // ---------------------------------------------------------------

    private Booking paidBooking() {
        return Booking.builder().travelId("travel-1").userId("user-1").status(BookingStatus.COMPLETED).build();
    }

    private TravelDTO travelThatEnds(Instant endDate) {
        return new TravelDTO("travel-1", new BigDecimal("500"), endDate.minus(5, ChronoUnit.DAYS), endDate,
                "manager-1");
    }

    @Test
    @DisplayName("hasUnfinishedBookings should be true when a paid travel is not finished")
    void hasUnfinishedBookings_travelNotFinished_shouldReturnTrue() {
        // Arrange
        when(bookingRepository.findByUserIdAndStatus("user-1", BookingStatus.COMPLETED))
                .thenReturn(List.of(paidBooking()));
        when(travelClient.getById("travel-1", ""))
                .thenReturn(travelThatEnds(Instant.now().plus(1, ChronoUnit.DAYS)));

        // Act & Assert
        assertThat(bookingService.hasUnfinishedBookings("user-1")).isTrue();
    }

    @Test
    @DisplayName("hasUnfinishedBookings should be false when all the travels are finished")
    void hasUnfinishedBookings_travelFinished_shouldReturnFalse() {
        // Arrange
        when(bookingRepository.findByUserIdAndStatus("user-1", BookingStatus.COMPLETED))
                .thenReturn(List.of(paidBooking()));
        when(travelClient.getById("travel-1", ""))
                .thenReturn(travelThatEnds(Instant.now().minus(1, ChronoUnit.DAYS)));

        // Act & Assert
        assertThat(bookingService.hasUnfinishedBookings("user-1")).isFalse();
    }

    @Test
    @DisplayName("hasUnfinishedBookings should ignore the bookings of deleted travels")
    void hasUnfinishedBookings_travelDeleted_shouldReturnFalse() {
        // Arrange
        when(bookingRepository.findByUserIdAndStatus("user-1", BookingStatus.COMPLETED))
                .thenReturn(List.of(paidBooking()));
        when(travelClient.getById("travel-1", ""))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        // Act & Assert
        assertThat(bookingService.hasUnfinishedBookings("user-1")).isFalse();
    }

    @Test
    @DisplayName("deleteUserBookings should delete all the bookings of the user")
    void deleteUserBookings_shouldDeleteByUserId() {
        // Act
        bookingService.deleteUserBookings("user-1");

        // Assert
        verify(bookingRepository).deleteByUserId("user-1");
    }
}
