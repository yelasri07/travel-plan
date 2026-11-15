package com.travelplan.paymentservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.paymentservice.models.Payment;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    
    Optional<Payment> findByOrderId(String orderId);

}
