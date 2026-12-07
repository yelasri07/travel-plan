package com.travelplan.travelservice.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TravelProducer {
    private static final String REFUND_TOPIC = "travel-deletion-refund-events";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishRefundEvent(String event) {
        kafkaTemplate.send(
                REFUND_TOPIC,
                event);
    }

}