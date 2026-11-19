package com.travelplan.paymentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.paymentservice.models.Payment;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    
    boolean existsByTravelIdAndUserId(String travelId, String userId);

}
