package com.travelplan.paymentservice.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travelplan.paymentservice.services.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentConsumer {

    private final PaymentService paymentService;

    @KafkaListener(topics = "travel-deletion-refund-events", groupId = "paymentGroup")
    public void consumeTravelDeletionEvent(String event) {
        try {
            paymentService.travelDeletionRefundPayments(event);
        } catch (Exception e) {
            log.error(e.getMessage());
        }
    }

    @KafkaListener(topics = "user-cancelation-refund-events", groupId = "paymentGroup")
    public void consumeCancelationBookingEvent(String event) {
        try {
            paymentService.userCancelationRefundPayments(event);
        } catch (Exception e) {
            log.error(e.getMessage());
        }
    }

}