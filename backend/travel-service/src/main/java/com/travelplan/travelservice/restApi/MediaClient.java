package com.travelplan.travelservice.restApi;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "media-service")
public interface MediaClient {

    @PostMapping("/api/media/verify")
    public List<String> verifyMediaOwnership(
            @RequestBody List<String> mediaIds);

}
