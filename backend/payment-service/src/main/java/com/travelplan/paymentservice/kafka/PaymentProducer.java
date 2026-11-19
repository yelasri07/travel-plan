package com.travelplan.paymentservice.kafka;

import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentProducer {

    private static final String BOOKING_TOPIC = "booking-events";

    private final KafkaTemplate<String, Map<String, String>> kafkaTemplate;

    public void publishBookingEvent(Map<String, String> event) {
        kafkaTemplate.send(
                BOOKING_TOPIC,
                event);
    }

}
