package com.travelplan.paymentservice.models;

import java.math.BigDecimal;

import com.travelplan.paymentservice.models.enums.PayoutStatus;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor 
@Entity
@Table(name = "payouts")
public class Payout extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "manager_id", nullable = false)
    private String managerId;

    @Column(name = "paypal_email", nullable = false)
    private String paypalEmail;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "paypal_batch_id", unique = true)
    private String paypalBatchId;

    // @Enumerated(EnumType.STRING)
    // @Column(nullable = false)
    // private PayoutStatus status;

}