package com.travelplan.paymentservice.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.services.PaymentMethodsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/payments/methods")
@RequiredArgsConstructor
@Slf4j
public class PayementMethodsController {

    private final PaymentMethodsService paymentMethodsService;

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PAYMENT_PROVIDER_UPDATE')")
    public ResponseEntity<PaymentMethodsOutput> togglePaymentMethodStatus(
            @PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Toggle payment method status started", requestId);
        PaymentMethodsOutput response = paymentMethodsService.togglePaymentMethodStatus(id);
        return ResponseEntity.ok(response);
    }

}
