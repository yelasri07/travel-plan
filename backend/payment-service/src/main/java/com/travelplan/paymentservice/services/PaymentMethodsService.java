package com.travelplan.paymentservice.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsInput;
import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.mapper.PaymentMethodsMapper;
import com.travelplan.paymentservice.models.PaymentMethods;
import com.travelplan.paymentservice.models.enums.PaymentProvider;
import com.travelplan.paymentservice.repository.PaymentMethodsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentMethodsService {

    private final PaymentMethodsRepository paymentMethodsRepository;

    public PaymentMethodsOutput createPayment(PaymentMethodsInput input) {
        validateProvider(input.provider());

        if (paymentMethodsRepository.existsByProvider(input.provider())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment method with provider " + input.provider() + " already exists.");
        }

        PaymentMethods paymentMethod = PaymentMethods.builder()
                .provider(input.provider())
                .description(input.description())
                .build();

        PaymentMethods saved = paymentMethodsRepository.save(paymentMethod);
        return PaymentMethodsMapper.toPaymentMethodsOutput(saved);
    }

    // public List<PaymentMethodsOutput> getAllPayments() {
    // return paymentMethodsRepository.findAll()
    // .stream()
    // .map(this::mapToResponse)
    // .toList();
    // }

    // public PaymentMethodsOutput updatePayment(Long id, PaymentMethodsInput input)
    // {
    // validateProvider(input.provider());

    // Payment payment = paymentMethodsRepository.findById(id)
    // .orElseThrow(() -> new IllegalArgumentException("Payment method not found
    // with id: " + id));

    // payment.setProvider(input.provider());
    // payment.setDescription(input.description());

    // Payment updated = paymentMethodsRepository.save(payment);
    // return mapToResponse(updated);
    // }

    // public void deletePayment(Long id) {
    // if (!paymentMethodsRepository.existsById(id)) {
    // throw new IllegalArgumentException("Payment method not found with id: " +
    // id);
    // }
    // paymentMethodsRepository.deleteById(id);
    // }

    private void validateProvider(PaymentProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("Payment provider must be specified.");
        }
        if (provider != PaymentProvider.STRIPE && provider != PaymentProvider.PAYPAL) {
            throw new IllegalArgumentException("Invalid payment provider. Allowed values are STRIPE or PAYPAL.");
        }
    }

}
