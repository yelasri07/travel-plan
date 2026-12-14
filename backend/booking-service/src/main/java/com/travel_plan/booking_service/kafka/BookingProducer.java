package com.travel_plan.booking_service.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingProducer {

    private static final String REFUND_TOPIC = "user-cancelation-refund-events";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishBookingRefundEvent(final String paymentId) {
        kafkaTemplate.send(
                REFUND_TOPIC,
                paymentId);
    }

}