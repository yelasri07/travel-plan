package com.travelplan.paymentservice.controllers;

import java.math.BigDecimal;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.paymentservice.services.PayoutService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payouts")
@RequiredArgsConstructor
public class PayoutController {

    private final PayoutService payoutService;

    @PostMapping
    public String testPayout() throws Exception {

        return payoutService.sendPayout("batch-123", "item-123", "oualidelasri@gmail.com", new BigDecimal("1000"),
                "USD");

    }

}