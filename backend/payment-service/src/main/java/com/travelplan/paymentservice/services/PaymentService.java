package com.travelplan.paymentservice.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderStatus;
import com.travelplan.paymentservice.dto.PaymentDto.PaymentOutput;
import com.travelplan.paymentservice.kafka.PaymentProducer;
import com.travelplan.paymentservice.mapper.PaymentMapper;
import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.models.enums.PaymentStatus;
import com.travelplan.paymentservice.repository.PaymentRepository;
import com.travelplan.paymentservice.restApi.TravelClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaypalService paypalService;
    private final StringRedisTemplate redisTemplate;
    private final PaymentProducer paymentProducer;
    private final TravelClient travelClient;

    public Order createPayment(final String travelId, final String userId, final String managerId) throws Exception {
        String seatKeyFormat = "seat:" + travelId + ":" + managerId + ":" + userId;
        String travelPrice = redisTemplate.opsForValue().get(seatKeyFormat);
        if (travelPrice == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You didn't book this trip.");
        }

        if (paymentRepository.existsByTravelIdAndUserIdAndStatus(travelId, userId, PaymentStatus.COMPLETED)) {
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
            String captureId = order.getPurchaseUnits().stream()
                    .flatMap(unit -> unit.getPayments().getCaptures().stream())
                    .filter(capture -> "COMPLETED".equals(
                            capture.getStatus().toString()))
                    .map(capture -> capture.getId())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "No completed PayPal capture found."));

            Payment payment = Payment.builder()
                    .price(new BigDecimal(travelPrice))
                    .orderId(orderId)
                    .travelId(travelId)
                    .userId(userId)
                    .captureId(captureId)
                    .managerId(managerId)
                    .status(PaymentStatus.COMPLETED)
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

    public List<Payment> getWithdrawablePayments(final String managerId) {
        List<Payment> payments = paymentRepository.findByManagerIdAndPayoutIsNullAndStatus(managerId,
                PaymentStatus.COMPLETED);
        if (payments.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No available earnings");
        }

        List<String> travelIds = payments.stream()
                .map(p -> p.getTravelId()).collect(Collectors.toList());

        List<String> completedTravelIds = travelClient.getTravelByIds(travelIds);

        payments = payments.stream()
                .filter(payment -> completedTravelIds.contains(payment.getTravelId()))
                .toList();

        if (payments.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No earnings available for completed travels.");
        }

        return payments;
    }

    public List<Payment> savePayments(List<Payment> payments) {
        return paymentRepository.saveAll(payments);
    }

    public void releasePayments(final String payoutId) {
        paymentRepository.releasePaymentsByPayoutId(payoutId);
    }

    public void travelDeletionRefundPayments(final String travelId)
            throws Exception {

        List<Payment> payments = paymentRepository.findByTravelIdAndStatus(travelId, PaymentStatus.COMPLETED);

        if (payments.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No payments found for this travel.");
        }

        for (Payment payment : payments) {
            if (payment.getCaptureId() == null) {
                continue;
            }

            paypalService.refundCapture(payment.getCaptureId(), payment.getId());
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        }
    }

    public void userCancelationRefundPayments(final String paymentId) throws Exception {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        paypalService.refundCapture(payment.getCaptureId(), payment.getId());
        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);
    }

    public List<PaymentOutput> getUserEearnings(final String user) {
        return getWithdrawablePayments(user).stream()
                .map(p -> PaymentMapper.paymentToPaymentOutput(p)).toList();
    }

}
