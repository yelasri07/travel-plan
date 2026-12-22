package com.travelplan.paymentservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
}
