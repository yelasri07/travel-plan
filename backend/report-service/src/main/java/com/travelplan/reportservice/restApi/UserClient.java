package com.travelplan.reportservice.restApi;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.travelplan.reportservice.config.FeignClientConfiguration;
import com.travelplan.reportservice.dto.UserDTO;

@FeignClient(name = "user-service", configuration = FeignClientConfiguration.class)
public interface UserClient {

    @GetMapping("users/{id}")
    public UserDTO getById(@PathVariable String id);

}
