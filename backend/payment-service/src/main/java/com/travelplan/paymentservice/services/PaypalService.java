package com.travelplan.paymentservice.services;

import java.io.IOException;
import java.util.Arrays;

import org.springframework.stereotype.Service;

import com.paypal.sdk.PaypalServerSdkClient;
import com.paypal.sdk.controllers.OrdersController;
import com.paypal.sdk.controllers.PaymentsController;
import com.paypal.sdk.exceptions.ApiException;
import com.paypal.sdk.exceptions.ErrorException;
import com.paypal.sdk.http.response.ApiResponse;
import com.paypal.sdk.models.AmountWithBreakdown;
import com.paypal.sdk.models.CaptureOrderInput;
import com.paypal.sdk.models.CheckoutPaymentIntent;
import com.paypal.sdk.models.CreateOrderInput;
import com.paypal.sdk.models.Order;
import com.paypal.sdk.models.OrderRequest;
import com.paypal.sdk.models.PurchaseUnitRequest;
import com.paypal.sdk.models.RefundCapturedPaymentInput;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaypalService {

    private final PaypalServerSdkClient client;

    public Order createOrder(final String price) throws IOException, ApiException {

        CreateOrderInput createOrderInput = new CreateOrderInput.Builder(
                null,
                new OrderRequest.Builder(
                        CheckoutPaymentIntent.CAPTURE,
                        Arrays.asList(
                                new PurchaseUnitRequest.Builder(
                                        new AmountWithBreakdown.Builder(
                                                "USD",
                                                price)
                                                .build())
                                        .build()))
                        .build())
                .build();

        OrdersController ordersController = client.getOrdersController();

        ApiResponse<Order> apiResponse = ordersController.createOrder(createOrderInput);

        return apiResponse.getResult();

    }

    public Order captureOrders(final String orderID) throws IOException, ApiException {
        CaptureOrderInput ordersCaptureInput = new CaptureOrderInput.Builder(
                orderID,
                null)
                .build();
        OrdersController ordersController = client.getOrdersController();
        ApiResponse<Order> apiResponse = ordersController.captureOrder(ordersCaptureInput);
        return apiResponse.getResult();
    }

    public void refundCapture(
            final String captureId,
            final String requestId) throws Exception {

        PaymentsController paymentsController = client.getPaymentsController();

        RefundCapturedPaymentInput input = new RefundCapturedPaymentInput.Builder(
                captureId,
                null)
                .prefer(
                        "return=minimal")
                .build();

        paymentsController.refundCapturedPaymentAsync(input).thenAccept(result -> {
        }).exceptionally(exception -> {
            Throwable cause = exception.getCause();
            if (cause instanceof ErrorException) {
                ErrorException errorException = (ErrorException) cause;
                errorException.printStackTrace();
            } else {
                // fallback for unexpected errors
                exception.printStackTrace();
            }

            return null;
        });

    }

}