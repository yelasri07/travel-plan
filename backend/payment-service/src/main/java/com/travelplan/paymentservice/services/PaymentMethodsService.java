package com.travelplan.paymentservice.services;

import java.util.List;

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

    public PaymentMethodsOutput createPaymentMethod(PaymentMethodsInput input) {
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

    public List<PaymentMethodsOutput> getAllPaymentMethods() {
        return paymentMethodsRepository.findAll()
                .stream()
                .map(PaymentMethodsMapper::toPaymentMethodsOutput)
                .toList();
    }

    public PaymentMethodsOutput updatePaymentMethod(String id, PaymentMethodsInput input) {
        PaymentMethods provider = getPaymentMethod(id);

        provider.setDescription(input.description());

        PaymentMethods updated = paymentMethodsRepository.save(provider);
        return PaymentMethodsMapper.toPaymentMethodsOutput(updated);
    }

    public void deletePaymentMethod(final String id) {
        PaymentMethods provider = getPaymentMethod(id);
        paymentMethodsRepository.delete(provider);
    }

    public PaymentMethods getPaymentMethod(final String id) {
        return this.paymentMethodsRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Whoops! provider not found."));
    }

    private void validateProvider(PaymentProvider provider) {
        if (provider == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider must be specified.");
        }
    }

}
