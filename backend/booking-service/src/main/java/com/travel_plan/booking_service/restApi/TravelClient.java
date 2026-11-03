package com.travel_plan.booking_service.restApi;

import org.springframework.cloud.openfeign.FeignClient;

import com.travel_plan.booking_service.config.FeignClientConfiguration;

@FeignClient(name = "travel-service", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    
    
}
