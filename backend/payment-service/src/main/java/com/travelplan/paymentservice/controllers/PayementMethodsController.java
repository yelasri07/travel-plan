package com.travelplan.paymentservice.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsInput;
import com.travelplan.paymentservice.dto.PaymentMethodsDTO.PaymentMethodsOutput;
import com.travelplan.paymentservice.services.PaymentMethodsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payments/methods")
@RequiredArgsConstructor
public class PayementMethodsController {

    private final PaymentMethodsService paymentMethodsService;

    @PostMapping
    public ResponseEntity<PaymentMethodsOutput> createPayment(@Valid @RequestBody PaymentMethodsInput input) {
        PaymentMethodsOutput response = paymentMethodsService.createPayment(input);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // @GetMapping
    // public ResponseEntity<List<PaymentResponse>> getAllPayments() {
    // List<PaymentResponse> response = paymentMethodsService.getAllPayments();
    // return ResponseEntity.ok(response);
    // }

    // @PutMapping("/{id}")
    // public ResponseEntity<PaymentResponse> updatePayment(
    // @PathVariable Long id,
    // @Valid @RequestBody PaymentInput input) {
    // PaymentResponse response = paymentMethodsService.updatePayment(id, input);
    // return ResponseEntity.ok(response);
    // }

    // @DeleteMapping("/{id}")
    // public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
    // paymentMethodsService.deletePayment(id);
    // return ResponseEntity.noContent().build();
    // }

}
