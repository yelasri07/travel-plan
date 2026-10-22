package com.travelplan.paymentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.paymentservice.models.PaymentMethods;
import com.travelplan.paymentservice.models.enums.PaymentProvider;

public interface PaymentMethodsRepository extends JpaRepository<PaymentMethods, String> {

    boolean existsByProvider(PaymentProvider provider);

}
