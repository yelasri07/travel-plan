package com.travelplan.paymentservice.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.models.enums.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    List<Payment> findByTravelIdAndStatus(String travelId, PaymentStatus status);
    
    boolean existsByTravelIdAndUserIdAndStatus(String travelId, String userId, PaymentStatus status);

    List<Payment> findByManagerIdAndPayoutIsNullAndStatus(String managerId, PaymentStatus status);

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

    @Query("""
        SELECT COALESCE(SUM(p.price), 0)
        FROM Payment p
        WHERE p.status = :status
    """)
    BigDecimal sumByStatus(@Param("status") PaymentStatus status);

    @Query("""
        SELECT COALESCE(SUM(p.price), 0)
        FROM Payment p
        WHERE p.managerId = :managerId
        AND p.status = :status
    """)
    BigDecimal sumByManagerIdAndStatus(@Param("managerId") String managerId, @Param("status") PaymentStatus status);

    long countByStatus(PaymentStatus status);

    List<Payment> findByStatusAndCreatedAtAfter(PaymentStatus status, Instant createdAt);

    List<Payment> findByUserId(String userId);

    @Query("""
        SELECT p.managerId, COALESCE(SUM(p.price), 0)
        FROM Payment p
        WHERE p.status = :status
        GROUP BY p.managerId
    """)
    List<Object[]> sumByManager(@Param("status") PaymentStatus status);

}
