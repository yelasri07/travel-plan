package com.travelplan.paymentservice.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsInput;
import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.services.PaymentMethodsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/payments/methods")
@RequiredArgsConstructor
@Slf4j
public class PayementMethodsController {

    private final PaymentMethodsService paymentMethodsService;

    @PostMapping
    @PreAuthorize("hasAuthority('PAYMENT_PROVIDER_CREATE')")
    public ResponseEntity<PaymentMethodsOutput> createPaymentMethod(@Valid @RequestBody PaymentMethodsInput input,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Create provider started", requestId);
        PaymentMethodsOutput response = paymentMethodsService.createPaymentMethod(input);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PAYMENT_PROVIDER_READ')")
    public ResponseEntity<List<PaymentMethodsOutput>> getAllPaymentMethods(
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Read providers started", requestId);
        List<PaymentMethodsOutput> response = paymentMethodsService.getAllPaymentMethods();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PAYMENT_PROVIDER_UPDATE')")
    public ResponseEntity<PaymentMethodsOutput> updatePaymentMethod(
            @PathVariable String id,
            @Valid @RequestBody PaymentMethodsInput input,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Update provider started", requestId);
        PaymentMethodsOutput response = paymentMethodsService.updatePaymentMethod(id, input);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PAYMENT_PROVIDER_DELETE')")
    public ResponseEntity<Void> deletePaymentMethod(@PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Delete provider started", requestId);
        paymentMethodsService.deletePaymentMethod(id);
        return ResponseEntity.noContent().build();
    }

}
