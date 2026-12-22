package com.travelplan.userservice.mapper;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;

import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.models.User;

public class UserMapper {

    public static UserOutput toUserOutput(User user, String token) {
        return toUserOutput(user, token, true);
    }

    public static UserOutput toUserOutput(User user, String token, boolean includeEmail) {
        Set<String> authorities = user.getAuthorities() == null ? Set.of()
                : user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet());

        return UserOutput.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(includeEmail ? user.getEmail() : null)
                .token(token)
                .role(user.getRole().getName().toString())
                .authorities(authorities)
                .created_at(user.getCreatedAt())
                .updated_at(user.getUpdatedAt())
                .build();
    }

}