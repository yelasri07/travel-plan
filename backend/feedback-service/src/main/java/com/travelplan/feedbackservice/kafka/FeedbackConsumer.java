package com.travelplan.feedbackservice.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travelplan.feedbackservice.services.FeedbackService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class FeedbackConsumer {

    private final FeedbackService feedbackService;

    // message = the user id (sent by user-service when an account is deleted)
    @KafkaListener(topics = "user-deletion-events", groupId = "feedbackGroup")
    public void consumeUserDeletion(String userId) {
        feedbackService.deleteUserFeedbacks(userId);
    }

}
