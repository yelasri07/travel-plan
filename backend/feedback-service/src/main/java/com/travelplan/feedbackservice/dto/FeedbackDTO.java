package com.travelplan.feedbackservice.dto;

import java.time.Instant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

public class FeedbackDTO {

    public record FeedbackInput(
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        Integer rating,

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        String comment
    ) {
        public FeedbackInput {
            comment = comment == null ? "" : comment.trim();
        }
    }

    @Builder
    public record FeedbackOutput(
        String id,
        String travel_id,
        String user_id,
        String username,
        String manager_id,
        int rating,
        String comment,
        Instant created_at,
        Instant updated_at
    ) {}

    // average_rating is 0 when there is no feedback yet
    public record RatingSummary(
        double average_rating,
        long count
    ) {}

}
