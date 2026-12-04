package com.travelplan.paymentservice.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderStatus;
import com.travelplan.paymentservice.kafka.PaymentProducer;
import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaypalService paypalService;
    private final StringRedisTemplate redisTemplate;
    private final PaymentProducer paymentProducer;

    public Order createPayment(final String travelId, final String userId, final String managerId) throws Exception {
        String seatKeyFormat = "seat:" + travelId + ":" + managerId + ":" + userId;
        String travelPrice = redisTemplate.opsForValue().get(seatKeyFormat);
        if (travelPrice == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You didn't book this trip.");
        }

        if (paymentRepository.existsByTravelIdAndUserId(travelId, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already book this trip.");
        }

        Order order = paypalService.createOrder(travelPrice);

        String paymentKeyFormat = "payment:" + travelId + ":" + managerId + ":" + userId + ":" + order.getId();
        redisTemplate.opsForValue().set(paymentKeyFormat, travelPrice, Duration.ofMinutes(30));

        return order;
    }

    public Order capturePaymentAndReserveSeat(final String orderId, final String travelId, final String userId,
            final String managerId)
            throws Exception {
        String paymentKeyFormat = "payment:" + travelId + ":" + managerId + ":" + userId + ":" + orderId;
        String travelPrice = redisTemplate.opsForValue().get(paymentKeyFormat);
        if (travelPrice == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found or expired.");
        }

        Order order = paypalService.captureOrders(orderId);

        if (order.getStatus().equals(OrderStatus.COMPLETED)) {
            Payment payment = Payment.builder()
                    .price(new BigDecimal(travelPrice))
                    .orderId(orderId)
                    .travelId(travelId)
                    .userId(userId)
                    .managerId(managerId)
                    .build();

            paymentRepository.save(payment);

            paymentProducer.publishBookingEvent(
                    Map.of(
                            "price", travelPrice,
                            "travel_id", travelId,
                            "user_id", userId,
                            "payment_id", payment.getId()));
        }

        return order;
    }

}
