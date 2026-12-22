package com.travelplan.reportservice.dto;

// only the user fields this service needs
public record UserDTO(
        String id,
        String username) {
}
