package com.travelplan.userservice.controllers;

import com.travelplan.userservice.dto.UserDTO;
import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.services.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public UserOutput login(@Valid @RequestBody UserDTO.LoginInput request) {
        return authService.login(request);
    }

    // @PostMapping("/register")
    // @ResponseStatus(code = HttpStatus.CREATED)
    // public UserDTO.UserOutput register(@Valid @RequestBody UserDTO.RegisterInput
    // request) {
    // return authService.register(request);
    // }

}
