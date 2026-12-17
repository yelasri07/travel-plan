package com.travelplan.feedbackservice.dto;

// only the user fields this service needs
public record UserDTO(
        String id,
        String username) {
}
