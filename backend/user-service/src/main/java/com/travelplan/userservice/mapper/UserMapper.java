package com.travelplan.userservice.mapper;

import java.util.Set;

import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.models.User;

public class UserMapper {

    public static UserOutput toUserOutput(User user, String token, String role, Set<String> authorities) {
        return UserOutput.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .role(role)
                .authorities(authorities)
                .build();
    }

}