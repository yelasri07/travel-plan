package com.travelplan.feedbackservice.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackInput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackOutput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.RatingSummary;
import com.travelplan.feedbackservice.services.FeedbackService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.Map;

@RestController
@RequestMapping("/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    // create or edit my feedback for a travel
    @PostMapping("/travels/{travelId}")
    @PreAuthorize("hasAuthority('FEEDBACK_CREATE')")
    public FeedbackOutput saveFeedback(
            @PathVariable String travelId,
            @Valid @RequestBody FeedbackInput input,
            @AuthenticationPrincipal String userId) {

        return feedbackService.saveFeedback(travelId, userId, input);
    }

    @GetMapping("/travels/{travelId}")
    public Page<FeedbackOutput> getTravelFeedbacks(
            @PathVariable String travelId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return feedbackService.getTravelFeedbacks(travelId, pageable);
    }

    // 204 No Content when I did not give feedback yet
    @GetMapping("/travels/{travelId}/me")
    public ResponseEntity<FeedbackOutput> getMyFeedback(
            @PathVariable String travelId,
            @AuthenticationPrincipal String userId) {

        FeedbackOutput feedback = feedbackService.getMyFeedback(travelId, userId);
        if (feedback == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(feedback);
    }

    @GetMapping("/travels/{travelId}/summary")
    public RatingSummary getTravelRatingSummary(@PathVariable String travelId) {
        return feedbackService.getTravelRatingSummary(travelId);
    }

    @GetMapping("/managers/{managerId}")
    public Page<FeedbackOutput> getManagerFeedbacks(
            @PathVariable String managerId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return feedbackService.getManagerFeedbacks(managerId, pageable);
    }

    @GetMapping("/managers/{managerId}/summary")
    public RatingSummary getManagerRatingSummary(@PathVariable String managerId) {
        return feedbackService.getManagerRatingSummary(managerId);
    }

    @GetMapping("/users/{userId}")
    public Page<FeedbackOutput> getUserFeedbacks(
            @PathVariable String userId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return feedbackService.getUserFeedbacks(userId, pageable);
    }

    @GetMapping("/admin/recent")
    @PreAuthorize("hasAuthority('USER_READ')")
    public Page<FeedbackOutput> getAdminFeedbacks(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return feedbackService.getAdminFeedbacks(pageable);
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasAuthority('USER_READ')")
    public Map<String, Object> getAdminStats() {
        return feedbackService.getAdminStats();
    }

}
