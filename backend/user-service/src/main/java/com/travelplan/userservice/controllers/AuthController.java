package com.travelplan.userservice.controllers;

import com.travelplan.userservice.dto.UserDTO;
import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.services.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Slf4j 
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public UserOutput login(@Valid @RequestBody UserDTO.LoginInput request,
            @RequestHeader("X-Request-ID") String requestId) {

        log.info("requestId={} Sign-in user started", requestId);
        return authService.login(request);
    }

    @PostMapping("/register")
    @ResponseStatus(code = HttpStatus.CREATED)
    public UserDTO.UserOutput register(@Valid @RequestBody UserDTO.RegisterInput
    request) {
    return authService.register(request);
    }

}
