package com.travelplan.paymentservice.mapper;

import com.travelplan.paymentservice.dto.PaymentDto.PaymentOutput;
import com.travelplan.paymentservice.models.Payment;

public class PaymentMapper {

    public static PaymentOutput paymentToPaymentOutput(Payment payment) {
        return PaymentOutput.builder()
                .id(payment.getId())
                .price(payment.getPrice())
                .manager_id(payment.getManagerId())
                .user_id(payment.getUserId())
                .travel_id(payment.getTravelId())
                .status(payment.getStatus())
                .build();
    }

}