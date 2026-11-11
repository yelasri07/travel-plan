package com.travelplan.paymentservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.paypal.base.rest.APIContext;

@Configuration 
public class PaypalConfig {
    
    @Value("${PAYPAL_CLIENT_ID}")
    private String clientId;
    @Value("${PAYPAL_CLIENT_SECRET}")
    private String clientSecret;
    @Value("${PAYPAL_MODE}")
    private String mode;

    @Bean 
    public APIContext apiContext() {
        return new APIContext(clientId, clientSecret, mode);
    }

}
