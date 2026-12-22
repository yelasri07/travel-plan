package com.travelplan.userservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.travelplan.userservice.config.FeignClientConfiguration;

@FeignClient(name = "travel-service", configuration = FeignClientConfiguration.class)
public interface TravelClient {

    // true when the manager still has a travel that is not finished
    @GetMapping("travels/users/{id}/unfinished")
    public boolean hasUnfinishedTravels(@PathVariable String id);

}
