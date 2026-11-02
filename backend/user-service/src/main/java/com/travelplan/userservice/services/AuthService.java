package com.travelplan.userservice.services;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import com.travelplan.userservice.dto.UserDTO.LoginInput;
import com.travelplan.userservice.dto.UserDTO.RegisterInput;
import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.exception.BadRequestException;
import com.travelplan.userservice.mapper.UserMapper;
import com.travelplan.userservice.models.User;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;

    public UserOutput login(final LoginInput userData) {
        try {
            final var auth = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(userData.username(), userData.password()));

            User user = (User) auth.getPrincipal();
            return userConnection(user);
        } catch (Exception e) {
            log.error(e.getMessage());
            throw new BadRequestException("Invalid credentails.");
        }
    }

    public UserOutput register(RegisterInput input) {
        User user = this.userService.createUser(input);
        return userConnection(user);
    }

    private UserOutput userConnection(final User user) {
        Set<String> authorities = user.getAuthorities().stream().map(p -> p.toString()).collect(Collectors.toSet());
        final String token = jwtService.generateToken(user.getId(), user.getUsername(), authorities);
        return UserMapper.toUserOutput(user, token);
    }

}
