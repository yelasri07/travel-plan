package com.travelplan.paymentservice.controllers;

import org.springframework.web.bind.annotation.RestController;

import com.paypal.sdk.models.Order;
import com.travelplan.paymentservice.services.PaymentService;

import lombok.RequiredArgsConstructor;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments/orders")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/travels/{travelId}")
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> createOrder(@PathVariable String travelId, @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal String userId) throws Exception {
        Order response = paymentService.createPayment(travelId, userId, request.get("manager_id").toString());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/{orderID}/capture")
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> captureOrder(@PathVariable String orderID, @RequestBody Map<String, String> request,
            @AuthenticationPrincipal String userId) throws Exception {
        Order response = paymentService.capturePaymentAndReserveSeat(orderID, request.get("travel_id"), userId,
                request.get("manager_id"));
        return new ResponseEntity<Order>(response, HttpStatus.OK);
    }

}