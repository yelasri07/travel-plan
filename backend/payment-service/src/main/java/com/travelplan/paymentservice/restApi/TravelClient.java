package com.travelplan.paymentservice.restApi;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.travelplan.paymentservice.config.FeignClientConfiguration;

@FeignClient(name = "travel-service", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    @PostMapping("/travels/by-ids")
    public List<String> getTravelByIds(
            @RequestBody List<String> mediaIds);

}