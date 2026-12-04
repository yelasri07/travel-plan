package com.travelplan.paymentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.paymentservice.models.Payout;

public interface PayoutRepository  extends JpaRepository<Payout, String> {

    
}