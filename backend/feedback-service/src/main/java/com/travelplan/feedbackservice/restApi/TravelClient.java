package com.travelplan.feedbackservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.travelplan.feedbackservice.config.FeignClientConfiguration;
import com.travelplan.feedbackservice.dto.TravelDTO;

@FeignClient(name = "travel-service", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    @GetMapping("travels/{id}")
    public TravelDTO getById(@PathVariable String id,
            @RequestHeader("X-Request-ID") String requestId);

}
