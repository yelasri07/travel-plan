package com.travelplan.userservice.mapper;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;

import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.models.User;

public class UserMapper {

    public static UserOutput toUserOutput(User user, String token) {
        Set<String> authorities = user.getAuthorities() == null ? Set.of()
                : user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet());

        return UserOutput.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .role(user.getRole().getName().toString())
                .authorities(authorities)
                .created_at(user.getCreatedAt())
                .updated_at(user.getUpdatedAt())
                .build();
    }

}