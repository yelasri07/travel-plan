package com.travelplan.reportservice.dto;

// only the travel fields this service needs
public record TravelDTO(
        String id,
        String user_id) {
}
