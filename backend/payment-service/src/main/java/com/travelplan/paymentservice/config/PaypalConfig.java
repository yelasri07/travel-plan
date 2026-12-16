package com.travelplan.paymentservice.config;

import org.slf4j.event.Level;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.paypal.core.PayPalEnvironment;
import com.paypal.core.PayPalHttpClient;
import com.paypal.sdk.Environment;
import com.paypal.sdk.PaypalServerSdkClient;
import com.paypal.sdk.authentication.ClientCredentialsAuthModel;

@Configuration
public class PaypalConfig {

    @Value("${PAYPAL_CLIENT_ID}")
    private String clientId;
    @Value("${PAYPAL_CLIENT_SECRET}")
    private String clientSecret;

    @Bean
    public PaypalServerSdkClient paypalServerSdkClient() {
        PaypalServerSdkClient client = new PaypalServerSdkClient.Builder()
                .loggingConfig(builder -> builder
                        .level(Level.DEBUG)
                        .requestConfig(logConfigBuilder -> logConfigBuilder.body(true))
                        .responseConfig(logConfigBuilder -> logConfigBuilder.headers(true)))
                .httpClientConfig(configBuilder -> configBuilder
                        .timeout(30))
                .clientCredentialsAuth(new ClientCredentialsAuthModel.Builder(
                        clientId,
                        clientSecret)
                        .build())
                .environment(Environment.SANDBOX)
                .build();

        return client;
    }

    @Bean
    public PayPalHttpClient paypalPayoutClient() {
        PayPalEnvironment environment = new PayPalEnvironment.Sandbox(
                clientId,
                clientSecret);

        return new PayPalHttpClient(environment);
    }

}
