package com.travelplan.feedbackservice.restApi;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.travelplan.feedbackservice.config.FeignClientConfiguration;

@FeignClient(name = "booking-service", configuration = FeignClientConfiguration.class)
public interface BookingClient {

    // checks the booking of the current user (the X-USER-ID header is forwarded)
    // returns {"status": "COMPLETED"}, {"status": "PENDING"} or {"status": ""}
    @PostMapping("booking/travels/{id}/check")
    public Map<String, String> checkUserBooking(@PathVariable String id);

}
