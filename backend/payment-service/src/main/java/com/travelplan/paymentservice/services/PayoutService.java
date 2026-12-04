
package com.travelplan.paymentservice.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.paypal.core.PayPalHttpClient;
import com.paypal.http.HttpResponse;
import com.paypal.payouts.CreatePayoutRequest;
import com.paypal.payouts.CreatePayoutResponse;
import com.paypal.payouts.Currency;
import com.paypal.payouts.PayoutItem;
import com.paypal.payouts.PayoutsGetRequest;
import com.paypal.payouts.PayoutsPostRequest;
import com.paypal.payouts.PayoutBatch;
import com.paypal.payouts.SenderBatchHeader;
import com.travelplan.paymentservice.models.Payment;
import com.travelplan.paymentservice.models.Payout;
import com.travelplan.paymentservice.repository.PaymentRepository;
import com.travelplan.paymentservice.repository.PayoutRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PayoutService {

    private final PayPalHttpClient paypalPayoutClient;
    private final PaymentRepository paymentRepository;
    private final PayoutRepository payoutRepository;

    public Map<String, String> withdrawal(Map<String, String> request, final String userId) throws IOException {
        Payout payout = createPayout(userId, request.get("email"));

        String batchId = UUID.randomUUID().toString();
        String itemId = UUID.randomUUID().toString();

        String paypalBatchId = sendPayout(
                batchId,
                itemId,
                payout.getPaypalEmail(),
                payout.getAmount());

        return getPayoutStatus(paypalBatchId);
    }

    public Map<String, String> getPayoutStatus(final String paypalBatchId) throws IOException {
        PayoutsGetRequest request = new PayoutsGetRequest(paypalBatchId)
                .page(1)
                .pageSize(10)
                .totalRequired(true);

        HttpResponse<PayoutBatch> response = paypalPayoutClient.execute(request);
        PayoutBatch payout = response.result();

        String batchStatus = String.valueOf(
                payout.batchHeader().batchStatus());

        if (!"SUCCESS".equals(batchStatus)) {
            return Map.of(
                    "message", "Payout is not completed yet.",
                    "batch_status", batchStatus,
                    "batch_id", payout.batchHeader().payoutBatchId());
        }

        String itemStatus = String.valueOf(
                payout.items().get(0).transactionStatus());

        if ("SUCCESS".equals(itemStatus)) {

            // here we should save the payout as done in db

            return Map.of(
                    "message", "Payout completed successfully!",
                    "item_status", itemStatus,
                    "batch_id", payout.batchHeader().payoutBatchId());
        }

        return Map.of(
                "message", "Payout not completed",
                "item_status", itemStatus,
                "batch_id", payout.batchHeader().payoutBatchId());
    }

    public String sendPayout(
            String batchId,
            String itemId,
            String paypalEmail,
            BigDecimal amount) throws IOException {

        PayoutItem item = new PayoutItem()
                .senderItemId(itemId)
                .receiver(paypalEmail)
                .note("Travel manager earnings")
                .amount(
                        new Currency()
                                .currency("USD")
                                .value(amount.setScale(2).toPlainString()));

        SenderBatchHeader header = new SenderBatchHeader()
                .senderBatchId(batchId)
                .emailSubject("Your travel earnings")
                .emailMessage("Your withdrawal has been submitted.")
                .recipientType("EMAIL");

        CreatePayoutRequest payoutRequest = new CreatePayoutRequest()
                .senderBatchHeader(header)
                .items(List.of(item));

        PayoutsPostRequest request = new PayoutsPostRequest()
                .requestBody(payoutRequest);

        HttpResponse<CreatePayoutResponse> response = paypalPayoutClient.execute(request);

        return response.result()
                .batchHeader()
                .payoutBatchId();
    }

    @Transactional
    private Payout createPayout(String managerId, String paypalEmail)
            throws IOException {

        List<Payment> payments = paymentRepository.findByManagerIdAndPayoutIsNull(managerId);

        if (payments.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No available earnings");
        }

        BigDecimal amount = payments.stream()
                .map(Payment::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Payout payout = Payout.builder()
                .managerId(managerId)
                .paypalEmail(paypalEmail)
                .amount(amount)
                .build();

        payoutRepository.save(payout);

        payments.forEach(payment -> payment.setPayout(payout));

        paymentRepository.saveAll(payments);

        return payout;
    }

}
