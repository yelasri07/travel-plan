package com.travelplan.paymentservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.sdk.models.CaptureStatus;
import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderStatus;
import com.paypal.sdk.models.OrdersCapture;
import com.paypal.sdk.models.PaymentCollection;
import com.paypal.sdk.models.PurchaseUnit;
import com.travelplan.paymentservice.kafka.PaymentProducer;
import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.models.enums.PaymentStatus;
import com.travelplan.paymentservice.repository.PaymentRepository;
import com.travelplan.paymentservice.restApi.TravelClient;

// PayPal, Redis, Kafka and the database are mocks: no real payment is made
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String SEAT_KEY = "seat:travel-1:manager-1:user-1";
    private static final String PAYMENT_KEY = "payment:travel-1:manager-1:user-1:order-1";

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaypalService paypalService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private PaymentProducer paymentProducer;

    @Mock
    private TravelClient travelClient;

    @InjectMocks
    private PaymentService paymentService;

    private Payment payment(String travelId, String price, PaymentStatus status) {
        return Payment.builder()
                .id("payment-" + travelId)
                .travelId(travelId)
                .userId("user-1")
                .managerId("manager-1")
                .captureId("capture-" + travelId)
                .price(new BigDecimal(price))
                .status(status)
                .build();
    }

    // ---------------------------------------------------------------
    // createPayment
    // ---------------------------------------------------------------

    @Test
    @DisplayName("createPayment should use the price saved in Redis, not a price sent by the user")
    void createPayment_seatReserved_shouldCreateOrder() throws Exception {
        // Arrange
        Order order = new Order.Builder().id("order-1").build();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(SEAT_KEY)).thenReturn("250.00");
        when(paypalService.createOrder("250.00")).thenReturn(order);

        // Act
        Order result = paymentService.createPayment("travel-1", "user-1", "manager-1");

        // Assert
        assertThat(result.getId()).isEqualTo("order-1");
        verify(valueOperations).set(PAYMENT_KEY, "250.00", Duration.ofMinutes(30));
    }

    @Test
    @DisplayName("createPayment should be refused when the user has no reserved seat")
    void createPayment_noSeat_shouldThrowBadRequest() {
        // Arrange
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(SEAT_KEY)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> paymentService.createPayment("travel-1", "user-1", "manager-1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(paypalService);
    }

    @Test
    @DisplayName("createPayment should be refused when the travel is already paid")
    void createPayment_alreadyPaid_shouldThrowConflict() {
        // Arrange
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(SEAT_KEY)).thenReturn("250.00");
        when(paymentRepository.existsByTravelIdAndUserIdAndStatus("travel-1", "user-1", PaymentStatus.COMPLETED))
                .thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> paymentService.createPayment("travel-1", "user-1", "manager-1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(paypalService);
    }

    // ---------------------------------------------------------------
    // capturePaymentAndReserveSeat
    // ---------------------------------------------------------------

    @Test
    @DisplayName("capture should save the payment and tell booking-service when PayPal says COMPLETED")
    void capture_completed_shouldSavePaymentAndSendEvent() throws Exception {
        // Arrange
        OrdersCapture capture = new OrdersCapture.Builder().id("capture-1").status(CaptureStatus.COMPLETED).build();
        PaymentCollection captures = new PaymentCollection.Builder().captures(List.of(capture)).build();
        PurchaseUnit unit = new PurchaseUnit.Builder().payments(captures).build();
        Order order = new Order.Builder().id("order-1").status(OrderStatus.COMPLETED)
                .purchaseUnits(List.of(unit)).build();

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(PAYMENT_KEY)).thenReturn("250.00");
        when(paypalService.captureOrders("order-1")).thenReturn(order);
        // the database creates the id when the payment is saved
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> {
            Payment payment = call.getArgument(0);
            payment.setId("payment-1");
            return payment;
        });

        // Act
        paymentService.capturePaymentAndReserveSeat("order-1", "travel-1", "user-1", "manager-1");

        // Assert
        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        assertThat(saved.getValue().getCaptureId()).isEqualTo("capture-1");
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo("250.00");
        assertThat(saved.getValue().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        verify(paymentProducer).publishBookingEvent(Map.of(
                "price", "250.00",
                "travel_id", "travel-1",
                "user_id", "user-1",
                "payment_id", "payment-1"));
    }

    @Test
    @DisplayName("capture should save nothing when PayPal did not complete the payment")
    void capture_notCompleted_shouldSaveNothing() throws Exception {
        // Arrange
        Order order = new Order.Builder().id("order-1").status(OrderStatus.PAYER_ACTION_REQUIRED).build();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(PAYMENT_KEY)).thenReturn("250.00");
        when(paypalService.captureOrders("order-1")).thenReturn(order);

        // Act
        paymentService.capturePaymentAndReserveSeat("order-1", "travel-1", "user-1", "manager-1");

        // Assert
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(paymentProducer);
    }

    @Test
    @DisplayName("capture should be refused when the order is unknown or expired")
    void capture_orderExpired_shouldThrowNotFound() {
        // Arrange
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(PAYMENT_KEY)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(
                () -> paymentService.capturePaymentAndReserveSeat("order-1", "travel-1", "user-1", "manager-1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(paypalService);
    }

    // ---------------------------------------------------------------
    // refunds
    // ---------------------------------------------------------------

    @Test
    @DisplayName("a canceled booking should be refunded with PayPal")
    void userCancelation_shouldRefundPayment() throws Exception {
        // Arrange
        Payment payment = payment("travel-1", "250.00", PaymentStatus.COMPLETED);
        when(paymentRepository.findById("payment-travel-1")).thenReturn(Optional.of(payment));

        // Act
        paymentService.userCancelationRefundPayments("payment-travel-1");

        // Assert
        verify(paypalService).refundCapture("capture-travel-1", "payment-travel-1");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verify(paymentRepository).save(payment);
    }

    // ---------------------------------------------------------------
    // earnings and statistics
    // ---------------------------------------------------------------

    @Test
    @DisplayName("a manager can withdraw only the money of travels that already started")
    void getWithdrawablePayments_shouldKeepOnlyStartedTravels() {
        // Arrange
        Payment started = payment("travel-1", "100.00", PaymentStatus.COMPLETED);
        Payment upcoming = payment("travel-2", "200.00", PaymentStatus.COMPLETED);
        when(paymentRepository.findByManagerIdAndPayoutIsNullAndStatus("manager-1", PaymentStatus.COMPLETED))
                .thenReturn(List.of(started, upcoming));
        when(travelClient.getTravelByIds(List.of("travel-1", "travel-2"))).thenReturn(List.of("travel-1"));

        // Act
        List<Payment> result = paymentService.getWithdrawablePayments("manager-1");

        // Assert
        assertThat(result).containsExactly(started);
    }

    @Test
    @DisplayName("hasWithdrawablePayments should be true when a finished travel is not paid out")
    void hasWithdrawablePayments_moneyLeft_shouldReturnTrue() {
        // Arrange
        when(paymentRepository.findByManagerIdAndPayoutIsNullAndStatus("manager-1", PaymentStatus.COMPLETED))
                .thenReturn(List.of(payment("travel-1", "100.00", PaymentStatus.COMPLETED)));
        when(travelClient.getTravelByIds(List.of("travel-1"))).thenReturn(List.of("travel-1"));

        // Act & Assert
        assertThat(paymentService.hasWithdrawablePayments("manager-1")).isTrue();
    }

    @Test
    @DisplayName("hasWithdrawablePayments should be false when there is no payment")
    void hasWithdrawablePayments_noMoney_shouldReturnFalse() {
        // Arrange
        when(paymentRepository.findByManagerIdAndPayoutIsNullAndStatus("manager-1", PaymentStatus.COMPLETED))
                .thenReturn(List.of());

        // Act & Assert
        assertThat(paymentService.hasWithdrawablePayments("manager-1")).isFalse();
    }

    @Test
    @DisplayName("refunded payments should not count in the total spent")
    void getUserPaymentStats_shouldIgnoreRefundsInTotal() {
        // Arrange
        when(paymentRepository.findByUserId("user-1")).thenReturn(List.of(
                payment("travel-1", "100.00", PaymentStatus.COMPLETED),
                payment("travel-2", "200.00", PaymentStatus.REFUNDED)));

        // Act
        Map<String, Object> stats = paymentService.getUserPaymentStats("user-1");

        // Assert
        assertThat(stats.get("total_spent")).isEqualTo(new BigDecimal("100.00"));
        assertThat(stats.get("completed_count")).isEqualTo(1L);
        assertThat(stats.get("refunded_count")).isEqualTo(1L);
    }

    @Test
    @DisplayName("getManagerIncome should return the sum of the completed payments")
    void getManagerIncome_shouldReturnTotal() {
        // Arrange
        when(paymentRepository.sumByManagerIdAndStatus("manager-1", PaymentStatus.COMPLETED))
                .thenReturn(new BigDecimal("300.00"));

        // Act
        Map<String, BigDecimal> income = paymentService.getManagerIncome("manager-1");

        // Assert
        assertThat(income.get("total_income")).isEqualByComparingTo("300.00");
    }
}
