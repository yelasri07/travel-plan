package com.travelplan.searchservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import com.travelplan.searchservice.config.FeignClientConfiguration;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.dto.TravelDTO.TravelPage;

@FeignClient(name = "travel-service", path = "/travels", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    @GetMapping
    TravelPage getTravels(@RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestHeader("X-Request-ID") String requestId);

    @GetMapping("/{id}")
    TravelOutput getTravel(@PathVariable("id") String id,
            @RequestHeader("X-Request-ID") String requestId);

}
