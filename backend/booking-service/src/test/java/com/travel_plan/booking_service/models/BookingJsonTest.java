package com.travel_plan.booking_service.models;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class BookingJsonTest {

    @Test
    @DisplayName("the JSON of a booking should use the names that the frontend reads")
    void toJson_shouldUseSnakeCaseNames() {
        // Arrange
        Booking booking = Booking.builder().travelId("travel-1").userId("user-1").paymentId("payment-1").build();

        // Act
        JsonNode json = JsonMapper.builder().build().valueToTree(booking);

        // Assert
        assertThat(json.get("travel_id").asString()).isEqualTo("travel-1");
        assertThat(json.get("user_id").asString()).isEqualTo("user-1");
        assertThat(json.get("payment_id").asString()).isEqualTo("payment-1");
        assertThat(json.has("travelId")).isFalse();
    }
}
