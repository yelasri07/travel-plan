package com.travelplan.paymentservice.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.mapper.PaymentMethodsMapper;
import com.travelplan.paymentservice.models.PaymentMethods;
import com.travelplan.paymentservice.models.enums.PaymentMethodStatus;
import com.travelplan.paymentservice.repository.PaymentMethodsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentMethodsService {

    private final PaymentMethodsRepository paymentMethodsRepository;

    public PaymentMethodsOutput togglePaymentMethodStatus(final String id) {

        PaymentMethods paymentMethod = paymentMethodsRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment method not found."));

        PaymentMethodStatus newStatus = paymentMethod.getStatus().equals(PaymentMethodStatus.ENABLED)
                ? PaymentMethodStatus.DISABLED
                : PaymentMethodStatus.ENABLED;

        paymentMethod.setStatus(newStatus);

        return PaymentMethodsMapper.toPaymentMethodsOutput(paymentMethodsRepository.save(paymentMethod));
    }

}
