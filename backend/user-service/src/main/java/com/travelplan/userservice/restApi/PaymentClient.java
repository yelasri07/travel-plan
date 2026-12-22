package com.travelplan.userservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.travelplan.userservice.config.FeignClientConfiguration;

@FeignClient(name = "payment-service", configuration = FeignClientConfiguration.class)
public interface PaymentClient {

    // true when the manager did not withdraw all their money
    @GetMapping("payouts/users/{id}/unpaid")
    public boolean hasUnpaidEarnings(@PathVariable String id);

}
