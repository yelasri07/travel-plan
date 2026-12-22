package com.travelplan.paymentservice.controllers;

import org.springframework.web.bind.annotation.RestController;

import com.paypal.sdk.models.Order;
import com.travelplan.paymentservice.dto.PaymentDto.PaymentOutput;
import com.travelplan.paymentservice.services.PaymentService;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders/travels/{travelId}")
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> createOrder(@PathVariable String travelId, @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal String userId) throws Exception {
        Order response = paymentService.createPayment(travelId, userId, request.get("manager_id").toString());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/orders/{orderID}/capture")
    @PreAuthorize("hasAuthority('PAYMENT_ORDER_CREATE')")
    public ResponseEntity<Order> captureOrder(@PathVariable String orderID, @RequestBody Map<String, String> request,
            @AuthenticationPrincipal String userId) throws Exception {
        Order response = paymentService.capturePaymentAndReserveSeat(orderID, request.get("travel_id"), userId,
                request.get("manager_id"));
        return new ResponseEntity<Order>(response, HttpStatus.OK);
    }

    // only the manager (owner) or an admin can see the earnings
    @GetMapping("/users/{userId}/earnings")
    @PreAuthorize("#userId.equals(principal) or hasAuthority('ROLE_ADMIN')")
    public List<PaymentOutput> getUserEarnings(@PathVariable String userId) {
        return paymentService.getUserEearnings(userId);
    }

    // total income of a manager, it does not go down after a withdrawal
    @GetMapping("/users/{userId}/income")
    @PreAuthorize("#userId.equals(principal) or hasAuthority('ROLE_ADMIN')")
    public Map<String, BigDecimal> getManagerIncome(@PathVariable String userId) {
        return paymentService.getManagerIncome(userId);
    }

    @GetMapping("/me/stats")
    public Map<String, Object> getMyPaymentStats(@AuthenticationPrincipal String userId) {
        return paymentService.getUserPaymentStats(userId);
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasAuthority('USER_READ')")
    public Map<String, Object> getAdminPaymentStats() {
        return paymentService.getAdminStats();
    }
    
}