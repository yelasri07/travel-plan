package com.travelplan.paymentservice.controllers;

import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paypal.sdk.exceptions.ApiException;
import com.paypal.sdk.models.Order;
import com.travelplan.paymentservice.services.PaypalService;

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments/orders")
public class PaymentController {

    private final PaypalService paypalService;
    private final ObjectMapper objectMapper;

    @PostMapping
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> createOrder(@RequestBody Map<String, Object> request) throws Exception {
        String cart = objectMapper.writeValueAsString(request.get("cart"));
        Order response = paypalService.createOrder(cart);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/{orderID}/capture")
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> captureOrder(@PathVariable String orderID) throws ApiException, IOException {
        Order response = paypalService.captureOrders(orderID);
        return new ResponseEntity<Order>(response, HttpStatus.OK);
    }

}