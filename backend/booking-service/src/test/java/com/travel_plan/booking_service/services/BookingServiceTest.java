package com.travel_plan.booking_service.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.travel_plan.booking_service.kafka.BookingProducer;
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
}
