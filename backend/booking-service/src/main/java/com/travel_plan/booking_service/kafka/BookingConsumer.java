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

    // message = the user id (sent by user-service when an account is deleted)
    // the message is a simple text, not JSON, so we use the String deserializer here
    @KafkaListener(topics = "user-deletion-events", groupId = "bookingGroup", properties = {
            "value.deserializer=org.apache.kafka.common.serialization.StringDeserializer",
            "auto.offset.reset=earliest"
    })
    public void consumeUserDeletion(String userId) {
        bookingService.deleteUserBookings(userId);
    }

}
