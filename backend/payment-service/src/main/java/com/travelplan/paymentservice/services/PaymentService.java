package com.travelplan.paymentservice.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    // true when the manager has money that they did not withdraw yet
    public boolean hasWithdrawablePayments(final String managerId) {
        try {
            getWithdrawablePayments(managerId);
            return true;
        } catch (ResponseStatusException e) {
            // 404 means that there is nothing to withdraw
            if (e.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                return false;
            }
            throw e;
        }
    }

    // all the money earned by the manager (already withdrawn or not)
    public Map<String, BigDecimal> getManagerIncome(final String managerId) {
        BigDecimal totalIncome = paymentRepository.sumByManagerIdAndStatus(managerId, PaymentStatus.COMPLETED);
        return Map.of("total_income", totalIncome);
    }

    public List<Payment> savePayments(List<Payment> payments) {
        return paymentRepository.saveAll(payments);
    }

    // an update query needs a transaction
    @Transactional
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

    public Map<String, Object> getUserPaymentStats(final String userId) {
        List<Payment> payments = paymentRepository.findByUserId(userId);
        BigDecimal totalSpent = payments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                .map(Payment::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long completedCount = payments.stream().filter(p -> p.getStatus() == PaymentStatus.COMPLETED).count();
        long refundedCount = payments.stream().filter(p -> p.getStatus() == PaymentStatus.REFUNDED).count();

        Map<String, Long> preferredMethods = new LinkedHashMap<>();
        // PayPal is the only supported payment provider for now
        if (!payments.isEmpty()) {
            preferredMethods.put("PAYPAL", (long) payments.size());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total_spent", totalSpent);
        result.put("completed_count", completedCount);
        result.put("refunded_count", refundedCount);
        result.put("preferred_methods", preferredMethods);
        return result;
    }

    public Map<String, Object> getAdminStats() {
        BigDecimal totalIncome = paymentRepository.sumByStatus(PaymentStatus.COMPLETED);
        long completedCount = paymentRepository.countByStatus(PaymentStatus.COMPLETED);
        long refundedCount = paymentRepository.countByStatus(PaymentStatus.REFUNDED);

        YearMonth currentMonth = YearMonth.now();
        Instant since = currentMonth.minusMonths(5).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<Payment> recentPayments = paymentRepository
                .findByStatusAndCreatedAtAfter(PaymentStatus.COMPLETED, since);

        Map<String, BigDecimal> monthlyIncome = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = currentMonth.minusMonths(i);
            monthlyIncome.put(month.toString(), BigDecimal.ZERO);
        }
        for (Payment payment : recentPayments) {
            if (payment.getCreatedAt() == null) {
                continue;
            }
            String key = YearMonth.from(payment.getCreatedAt().atZone(ZoneOffset.UTC)).toString();
            if (monthlyIncome.containsKey(key)) {
                monthlyIncome.put(key, monthlyIncome.get(key).add(payment.getPrice()));
            }
        }

        Map<String, BigDecimal> incomeByManager = new LinkedHashMap<>();
        for (Object[] row : paymentRepository.sumByManager(PaymentStatus.COMPLETED)) {
            incomeByManager.put((String) row[0], (BigDecimal) row[1]);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total_income", totalIncome);
        result.put("completed_count", completedCount);
        result.put("refunded_count", refundedCount);
        result.put("monthly_income", monthlyIncome);
        result.put("income_by_manager", incomeByManager);
        return result;
    }

}
