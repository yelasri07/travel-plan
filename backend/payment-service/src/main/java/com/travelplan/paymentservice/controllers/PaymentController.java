package com.travelplan.paymentservice.controllers;

import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@RestController 
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {

    // private final PaypalService paypalService;

    @PostMapping
    public void createPayment() {
        
    }
    
}