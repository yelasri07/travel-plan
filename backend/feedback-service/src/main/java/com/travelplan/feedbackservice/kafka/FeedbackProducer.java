package com.travelplan.feedbackservice.kafka;

import java.util.Map;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class FeedbackProducer {

    // read by the recommendation-service to save the rating in Neo4j
    private static final String RECOMMENDATION_FEEDBACK_TOPIC = "recommendation-feedback-events";

    private final KafkaTemplate<String, Map<String, String>> kafkaTemplate;

    public void publishFeedbackEvent(Map<String, String> event) {
        kafkaTemplate.send(
                RECOMMENDATION_FEEDBACK_TOPIC,
                event);
    }

}
