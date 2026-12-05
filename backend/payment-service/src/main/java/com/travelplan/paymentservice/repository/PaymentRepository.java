package com.travelplan.paymentservice.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.travelplan.paymentservice.models.Payment;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    
    boolean existsByTravelIdAndUserId(String travelId, String userId);

    List<Payment> findByManagerIdAndPayoutIsNull(String managerId);

    @Query("""
        SELECT COALESCE(SUM(p.price), 0)
        FROM Payment p
        WHERE p.managerId = :managerId
        AND p.payout IS NULL
    """)
    BigDecimal getAvailableEarnings(String managerId);

    @Modifying
    @Query("""
        UPDATE Payment p
        SET p.payout = NULL
        WHERE p.payout.id = :payoutId
    """)
    void releasePaymentsByPayoutId(String payoutId);

}
