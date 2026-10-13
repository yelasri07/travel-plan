package com.travelplan.travelservice.restApi;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.travelplan.travelservice.config.FeignClientConfiguration;

@FeignClient(name = "media-service", configuration = FeignClientConfiguration.class)
public interface MediaClient {

    @PostMapping("/media/verify")
    public List<String> verifyMediaOwnership(
            @RequestBody List<String> mediaIds);

}
