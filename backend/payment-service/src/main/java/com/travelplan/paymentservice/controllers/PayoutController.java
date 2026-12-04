package com.travelplan.paymentservice.controllers;

import java.io.IOException;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.paymentservice.services.PayoutService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payouts")
@RequiredArgsConstructor
public class PayoutController {

    private final PayoutService payoutService;

    @PostMapping("/")
    public Map<String, String> createPayout(@RequestBody Map<String, String> request,
            @AuthenticationPrincipal String userId)
            throws IOException {

        return payoutService.withdrawal(request, userId);
    }

    @PostMapping("/status")
    public Map<String, String> status(@RequestBody Map<String, String> request)
            throws IOException {

        return payoutService.getPayoutStatus(request.get("batch_id"));
    }

}