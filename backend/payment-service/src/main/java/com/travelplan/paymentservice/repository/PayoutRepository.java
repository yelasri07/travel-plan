package com.travelplan.paymentservice.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.paymentservice.models.Payout;
import com.travelplan.paymentservice.models.enums.PayoutStatus;

public interface PayoutRepository extends JpaRepository<Payout, String> {

    List<Payout> findByManagerId(String managerId);

    boolean existsByManagerIdAndStatus(String managerId, PayoutStatus status);

    Optional<Payout> findByManagerIdAndStatus(
            String managerId,
            PayoutStatus status);

}