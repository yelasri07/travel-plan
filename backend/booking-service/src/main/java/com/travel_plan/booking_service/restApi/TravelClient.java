package com.travel_plan.booking_service.restApi;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import com.travel_plan.booking_service.config.FeignClientConfiguration;
import com.travel_plan.booking_service.dto.TravelDTO;

@FeignClient(name = "travel-service", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    @PostMapping("travels/{id}/reserve")
    public Map<String, String> verifyAndReserveTravel(@PathVariable String id);

    @GetMapping("travels/{id}")
    public TravelDTO getById(@PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId);

}
