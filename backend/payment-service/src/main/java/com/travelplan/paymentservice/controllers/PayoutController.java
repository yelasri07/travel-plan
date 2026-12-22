package com.travelplan.paymentservice.controllers;

import java.io.IOException;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @PostMapping("/withdrawal")
    public Map<String, String> withdrawal(@RequestBody Map<String, String> request,
            @AuthenticationPrincipal String userId)
            throws IOException {

        return payoutService.withdrawal(request, userId);
    }

    @PostMapping("/status")
    public Map<String, String> status(@AuthenticationPrincipal String userId)
            throws IOException {

        return payoutService.getPayoutStatus(userId);
    }

    // used by user-service before it deletes an account
    @GetMapping("/users/{userId}/unpaid")
    @PreAuthorize("#userId.equals(principal) or hasAuthority('ROLE_ADMIN')")
    public boolean hasUnpaidEarnings(@PathVariable String userId) {
        return payoutService.hasUnpaidEarnings(userId);
    }

}