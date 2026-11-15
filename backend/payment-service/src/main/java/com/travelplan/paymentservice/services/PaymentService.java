package com.travelplan.paymentservice.services;

import java.math.BigDecimal;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderStatus;
import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.models.enums.PaymentStatus;
import com.travelplan.paymentservice.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaypalService paypalService;
    private final StringRedisTemplate redisTemplate;

    public Order createPayment(final String travelId, final String userId) throws Exception {
        String keyFormat = "seat:" + travelId + ":" + userId;
        String travelPrice = redisTemplate.opsForValue().get(keyFormat);
        if (travelPrice == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You didn't book this trip.");
        }

        Order order = paypalService.createOrder(travelPrice);

        Payment payment = Payment.builder()
                .price(new BigDecimal(travelPrice))
                .status(PaymentStatus.PENDING)
                .orderId(order.getId())
                .userId(userId)
                .travelId(travelId)
                .build();

        paymentRepository.save(payment);

        return order;
    }

    public Order capturePaymentAndReserveSeat(final String orderId) throws Exception {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));

        Order order = paypalService.captureOrders(orderId);
        if (order.getStatus().equals(OrderStatus.COMPLETED)) {
            payment.setStatus(PaymentStatus.COMPLETED);
            paymentRepository.save(payment);

            // Here we should send request to booking service to reserve a seat (using
            // kafka)
        }

        return order;
    }

}
