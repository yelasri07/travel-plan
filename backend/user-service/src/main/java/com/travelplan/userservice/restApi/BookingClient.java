package com.travelplan.userservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.travelplan.userservice.config.FeignClientConfiguration;

@FeignClient(name = "booking-service", configuration = FeignClientConfiguration.class)
public interface BookingClient {

    // true when the user paid for a travel that is not finished
    @GetMapping("booking/users/{id}/unfinished")
    public boolean hasUnfinishedBookings(@PathVariable String id);

}
