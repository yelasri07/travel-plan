package com.travelplan.paymentservice.bootstrap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.travelplan.paymentservice.models.PaymentMethods;
import com.travelplan.paymentservice.models.enums.PaymentMethodStatus;
import com.travelplan.paymentservice.models.enums.PaymentProvider;
import com.travelplan.paymentservice.repository.PaymentMethodsRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final PaymentMethodsRepository paymentMethodsRepository;

    @Override
    @Transactional
    public void run(String... args) {

        createIfNotExists(PaymentProvider.STRIPE);
        createIfNotExists(PaymentProvider.PAYPAL);
    }

    private void createIfNotExists(PaymentProvider provider) {

        if (paymentMethodsRepository.existsByProvider(provider)) {
            log.info("Payment provider {} already exists. Skipping initialization.", provider);
            return;
        }

        PaymentMethods paymentMethod = PaymentMethods.builder()
                .provider(provider)
                .status(PaymentMethodStatus.ENABLED)
                .build();

        paymentMethodsRepository.save(paymentMethod);

        log.info("Payment provider {} initialized successfully.", provider);
    }
}