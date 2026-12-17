package com.travelplan.feedbackservice.mapper;

import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackOutput;
import com.travelplan.feedbackservice.models.Feedback;

public class FeedbackMapper {

    public static FeedbackOutput toFeedbackOutput(Feedback feedback) {
        return FeedbackOutput.builder()
                .id(feedback.getId())
                .travel_id(feedback.getTravelId())
                .user_id(feedback.getUserId())
                .username(feedback.getUsername())
                .manager_id(feedback.getManagerId())
                .rating(feedback.getRating())
                .comment(feedback.getComment())
                .created_at(feedback.getCreatedAt())
                .updated_at(feedback.getUpdatedAt())
                .build();
    }

}
