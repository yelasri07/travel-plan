package com.travelplan.paymentservice.controllers;

import org.springframework.web.bind.annotation.RestController;

import com.paypal.api.payments.Payment;
import com.paypal.base.rest.PayPalRESTException;
import com.travelplan.paymentservice.services.PaypalService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@RestController 
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {

    private final PaypalService paypalService;

    @PostMapping
    public void createPayment() throws PayPalRESTException {
        Payment payment = paypalService.createPayment(10.0, "USD", "paypal", "sale", "Payment description", "google.com", "youtube.com");

        

        System.out.println("--------------------------------");
        System.out.println(payment.toString());
    }
    

}