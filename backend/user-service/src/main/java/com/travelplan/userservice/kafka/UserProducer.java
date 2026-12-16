package com.travelplan.userservice.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserProducer {

    private static final String RECOMMENDATION_USER_CREATION = "recommendation-user-creation-events";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishRecommendationUserCreation(final String userId) {
        kafkaTemplate.send(RECOMMENDATION_USER_CREATION, userId);
    }

}