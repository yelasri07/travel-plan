package com.travelplan.userservice.mapper;

import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.models.User;

public class UserMapper {

    public static UserOutput toUserOutput(User user, String token) {
        return UserOutput.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .build();
    }

}