package com.travelplan.reportservice.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.travelplan.reportservice.services.ReportService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ReportConsumer {

    private final ReportService reportService;

    // message = the user id (sent by user-service when an account is deleted)
    @KafkaListener(topics = "user-deletion-events", groupId = "reportGroup")
    public void consumeUserDeletion(String userId) {
        reportService.deleteUserReports(userId);
    }

}
