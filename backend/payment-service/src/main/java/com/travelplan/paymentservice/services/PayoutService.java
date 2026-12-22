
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
import com.paypal.http.exceptions.HttpException;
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
import com.travelplan.paymentservice.models.enums.PayoutStatus;
import com.travelplan.paymentservice.repository.PayoutRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PayoutService {

    private final PayPalHttpClient paypalPayoutClient;
    private final PaymentService paymentService;
    private final PayoutRepository payoutRepository;

    public Map<String, String> withdrawal(Map<String, String> request, final String userId) throws IOException {
        Payout payout = createPayout(userId, request.get("email"));

        String batchId = UUID.randomUUID().toString();
        String itemId = UUID.randomUUID().toString();

        String paypalBatchId;
        try {
            paypalBatchId = sendPayout(
                    batchId,
                    itemId,
                    payout.getPaypalEmail(),
                    payout.getAmount());
        } catch (HttpException e) {
            // 4xx: PayPal refused the payout, so no money was sent and the manager can try again
            // 5xx: we do not know if the money was sent, so we do not release it (it could be paid twice)
            if (e.statusCode() < 500) {
                paymentService.releasePayments(payout.getId());
                payout.setStatus(PayoutStatus.FAILED);
                payoutRepository.save(payout);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "PayPal refused the withdrawal. Your money is still available, please try again later.");
            }
            throw e;
        }

        payout.setPaypalBatchId(paypalBatchId);
        payoutRepository.save(payout);

        return getPayoutStatus(userId);
    }

    @Transactional
    public Map<String, String> getPayoutStatus(final String managerId) throws IOException {
        Payout dbPayout = payoutRepository
                .findByManagerIdAndStatus(managerId, PayoutStatus.PROCESSING)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No processing payout found for this user."));

        String paypalBatchId = dbPayout.getPaypalBatchId();

        if (paypalBatchId == null) {
            payoutRepository.delete(dbPayout);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The payout has not been submitted to PayPal yet.");
        }

        PayoutsGetRequest request = new PayoutsGetRequest(paypalBatchId)
                .page(1)
                .pageSize(10)
                .totalRequired(true);

        HttpResponse<PayoutBatch> response = paypalPayoutClient.execute(request);

        PayoutBatch paypalPayout = response.result();

        if (paypalPayout.items() == null || paypalPayout.items().isEmpty()) {
            return Map.of(
                    "message", "PayPal has not returned any payout items yet.",
                    "status", dbPayout.getStatus().name(),
                    "batch_id", paypalBatchId);
        }

        String itemStatus = String.valueOf(
                paypalPayout.items().get(0).transactionStatus());

        switch (itemStatus.toUpperCase()) {

            case "SUCCESS":
                dbPayout.setStatus(PayoutStatus.COMPLETED);
                break;
            case "PENDING":
            case "PROCESSING":
                dbPayout.setStatus(PayoutStatus.PROCESSING);
                break;
            default:
                paymentService.releasePayments(dbPayout.getId());
                dbPayout.setStatus(mapPayoutStatus(itemStatus));
                break;
        }

        payoutRepository.save(dbPayout);

        return Map.of(
                "message", "Payout status retrieved successfully.",
                "status", dbPayout.getStatus().name(),
                "item_status", itemStatus,
                "batch_id", paypalBatchId);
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

        if (payoutRepository.existsByManagerIdAndStatus(managerId, PayoutStatus.PROCESSING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have a payout in the process.");
        }

        List<Payment> payments = paymentService.getWithdrawablePayments(managerId);

        BigDecimal amount = payments.stream()
                .map(Payment::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Payout payout = Payout.builder()
                .managerId(managerId)
                .paypalEmail(paypalEmail)
                .amount(amount)
                .status(PayoutStatus.PROCESSING)
                .build();

        payoutRepository.save(payout);

        payments.forEach(payment -> payment.setPayout(payout));

        paymentService.savePayments(payments);

        return payout;
    }

    // true when the manager did not receive all their money yet
    public boolean hasUnpaidEarnings(final String managerId) {
        // a processing payout can still fail, and then the money comes back to the manager
        if (payoutRepository.existsByManagerIdAndStatus(managerId, PayoutStatus.PROCESSING)) {
            return true;
        }
        return paymentService.hasWithdrawablePayments(managerId);
    }

    // called when the account of the manager is deleted
    // we keep the payouts for accounting, but we remove the personal email
    public void removePaypalEmails(final String managerId) {
        List<Payout> payouts = payoutRepository.findByManagerId(managerId);

        for (Payout payout : payouts) {
            payout.setPaypalEmail("deleted");
        }
        payoutRepository.saveAll(payouts);
    }

    private PayoutStatus mapPayoutStatus(final String paypalStatus) {

        return switch (paypalStatus.toUpperCase()) {
            case "SUCCESS" -> PayoutStatus.COMPLETED;

            case "PENDING", "PROCESSING" -> PayoutStatus.PROCESSING;

            case "FAILED" -> PayoutStatus.FAILED;

            case "UNCLAIMED" -> PayoutStatus.UNCLAIMED;

            case "RETURNED" -> PayoutStatus.RETURNED;

            case "REFUNDED" -> PayoutStatus.REFUNDED;

            default -> PayoutStatus.valueOf(paypalStatus.toUpperCase());
        };
    }

}
