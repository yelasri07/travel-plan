package com.travelplan.paymentservice.mapper;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.models.PaymentMethods;

public class PaymentMethodsMapper {

    public static PaymentMethodsOutput toPaymentMethodsOutput(PaymentMethods paymentMethods) {
        return PaymentMethodsOutput.builder()
                .id(paymentMethods.getId())
                .provider(paymentMethods.getProvider())
                .status(paymentMethods.getStatus())
                .created_at(paymentMethods.getCreatedAt())
                .updated_at(paymentMethods.getUpdatedAt())
                .build();
    }

}
