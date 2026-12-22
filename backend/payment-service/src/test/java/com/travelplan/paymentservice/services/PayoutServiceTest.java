package com.travelplan.paymentservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.core.PayPalHttpClient;
import com.travelplan.paymentservice.models.Payout;
import com.travelplan.paymentservice.models.enums.PayoutStatus;
import com.travelplan.paymentservice.repository.PayoutRepository;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {

    @Mock
    private PayPalHttpClient paypalPayoutClient;

    @Mock
    private PaymentService paymentService;

    @Mock
    private PayoutRepository payoutRepository;

    @InjectMocks
    private PayoutService payoutService;

    @Test
    @DisplayName("a second withdrawal should be refused while the first one is processing")
    void withdrawal_alreadyProcessing_shouldThrowConflict() {
        // Arrange
        when(payoutRepository.existsByManagerIdAndStatus("manager-1", PayoutStatus.PROCESSING)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> payoutService.withdrawal(Map.of("email", "manager@example.com"), "manager-1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(payoutRepository, never()).save(any());
        verifyNoInteractions(paypalPayoutClient);
    }

    @Test
    @DisplayName("payout status should be 404 when there is no processing payout")
    void getPayoutStatus_noPayout_shouldThrowNotFound() {
        // Arrange
        when(payoutRepository.findByManagerIdAndStatus("manager-1", PayoutStatus.PROCESSING))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> payoutService.getPayoutStatus("manager-1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("removePaypalEmails should keep the payout but remove the email")
    void removePaypalEmails_shouldRemoveOnlyTheEmail() {
        // Arrange
        Payout payout = Payout.builder().id("payout-1").managerId("manager-1").amount(new BigDecimal("300.00"))
                .paypalEmail("manager@example.com").build();
        when(payoutRepository.findByManagerId("manager-1")).thenReturn(List.of(payout));

        // Act
        payoutService.removePaypalEmails("manager-1");

        // Assert
        assertThat(payout.getPaypalEmail()).isEqualTo("deleted");
        assertThat(payout.getAmount()).isEqualByComparingTo("300.00");
        verify(payoutRepository).saveAll(List.of(payout));
    }

    @Test
    @DisplayName("a processing payout should count as unpaid earnings")
    void hasUnpaidEarnings_processingPayout_shouldReturnTrue() {
        // Arrange
        when(payoutRepository.existsByManagerIdAndStatus("manager-1", PayoutStatus.PROCESSING)).thenReturn(true);

        // Act & Assert
        assertThat(payoutService.hasUnpaidEarnings("manager-1")).isTrue();
    }

    @Test
    @DisplayName("money not withdrawn should count as unpaid earnings")
    void hasUnpaidEarnings_moneyLeft_shouldReturnTrue() {
        // Arrange
        when(payoutRepository.existsByManagerIdAndStatus("manager-1", PayoutStatus.PROCESSING)).thenReturn(false);
        when(paymentService.hasWithdrawablePayments("manager-1")).thenReturn(true);

        // Act & Assert
        assertThat(payoutService.hasUnpaidEarnings("manager-1")).isTrue();
    }

    @Test
    @DisplayName("there are no unpaid earnings when everything is withdrawn")
    void hasUnpaidEarnings_everythingWithdrawn_shouldReturnFalse() {
        // Arrange
        when(payoutRepository.existsByManagerIdAndStatus("manager-1", PayoutStatus.PROCESSING)).thenReturn(false);
        when(paymentService.hasWithdrawablePayments("manager-1")).thenReturn(false);

        // Act & Assert
        assertThat(payoutService.hasUnpaidEarnings("manager-1")).isFalse();
    }
}
