
package com.travelplan.paymentservice.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PayoutService {

    private final PayPalHttpClient paypalPayoutClient;

    public String sendPayout(
            String batchId,
            String itemId,
            String paypalEmail,
            BigDecimal amount,
            String currency) throws IOException {

        PayoutItem item = new PayoutItem()
                .senderItemId(itemId)
                .receiver(paypalEmail)
                .note("Travel manager earnings")
                .amount(
                        new Currency()
                                .currency(currency)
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

    public PayoutBatch getPayoutStatus(
            String paypalBatchId) throws IOException {

        PayoutsGetRequest request = new PayoutsGetRequest(paypalBatchId)
                .page(1)
                .pageSize(10)
                .totalRequired(true);

        HttpResponse<PayoutBatch> response = paypalPayoutClient.execute(request);

        return response.result();
    }
}
