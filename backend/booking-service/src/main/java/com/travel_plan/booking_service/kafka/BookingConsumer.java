package com.travel_plan.booking_service.kafka;

import java.util.Map;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travel_plan.booking_service.services.BookingService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingConsumer {

    private final BookingService bookingService;

    @KafkaListener(topics = "booking-events", groupId = "bookingGroup")
    public void consumeBookingEvent(Map<String, String> event) {
        bookingService.createCompletedBooking(event);
    }

}
