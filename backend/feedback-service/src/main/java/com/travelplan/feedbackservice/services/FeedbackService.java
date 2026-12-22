package com.travelplan.feedbackservice.services;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackInput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackOutput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.RatingSummary;
import com.travelplan.feedbackservice.dto.TravelDTO;
import com.travelplan.feedbackservice.dto.UserDTO;
import com.travelplan.feedbackservice.kafka.FeedbackProducer;
import com.travelplan.feedbackservice.mapper.FeedbackMapper;
import com.travelplan.feedbackservice.models.Feedback;
import com.travelplan.feedbackservice.repository.FeedbackRepository;
import com.travelplan.feedbackservice.restApi.BookingClient;
import com.travelplan.feedbackservice.restApi.TravelClient;
import com.travelplan.feedbackservice.restApi.UserClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final TravelClient travelClient;
    private final BookingClient bookingClient;
    private final UserClient userClient;
    private final FeedbackProducer feedbackProducer;

    // creates the feedback, or updates it if the user already gave one for this travel
    public FeedbackOutput saveFeedback(final String travelId, final String userId, final FeedbackInput input) {
        TravelDTO travel = travelClient.getById(travelId, "");

        // rule 1: the travel must be finished
        if (travel.end_date().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You can give feedback only after the travel ends.");
        }

        // rule 2: the user must have a completed (paid) booking for this travel
        String bookingStatus = bookingClient.checkUserBooking(travelId).get("status");
        if (!"COMPLETED".equals(bookingStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only travelers who booked this travel can give feedback.");
        }

        // rule 3: only one feedback per travel, so we update the old one if it exists
        Feedback feedback = feedbackRepository.findByTravelIdAndUserId(travelId, userId)
                .orElse(new Feedback());

        UserDTO user = userClient.getById(userId);

        feedback.setTravelId(travelId);
        feedback.setUserId(userId);
        feedback.setUsername(user.username());
        feedback.setManagerId(travel.user_id());
        feedback.setRating(input.rating());
        feedback.setComment(input.comment());

        Feedback savedFeedback = feedbackRepository.save(feedback);

        feedbackProducer.publishFeedbackEvent(Map.of(
                "user_id", userId,
                "travel_id", travelId,
                "rating", String.valueOf(savedFeedback.getRating())));

        return FeedbackMapper.toFeedbackOutput(savedFeedback);
    }

    public Page<FeedbackOutput> getTravelFeedbacks(final String travelId, final Pageable pageable) {
        return feedbackRepository.findByTravelId(travelId, pageable)
                .map(FeedbackMapper::toFeedbackOutput);
    }

    // returns null when the user did not give feedback for this travel
    public FeedbackOutput getMyFeedback(final String travelId, final String userId) {
        Optional<Feedback> feedback = feedbackRepository.findByTravelIdAndUserId(travelId, userId);
        if (feedback.isEmpty()) {
            return null;
        }

        return FeedbackMapper.toFeedbackOutput(feedback.get());
    }

    public RatingSummary getTravelRatingSummary(final String travelId) {
        Double average = feedbackRepository.findAverageRatingByTravelId(travelId);
        long count = feedbackRepository.countByTravelId(travelId);
        return new RatingSummary(roundRating(average), count);
    }

    // all feedbacks on the travels of one travel manager
    public Page<FeedbackOutput> getManagerFeedbacks(final String managerId, final Pageable pageable) {
        return feedbackRepository.findByManagerId(managerId, pageable)
                .map(FeedbackMapper::toFeedbackOutput);
    }

    public RatingSummary getManagerRatingSummary(final String managerId) {
        Double average = feedbackRepository.findAverageRatingByManagerId(managerId);
        long count = feedbackRepository.countByManagerId(managerId);
        return new RatingSummary(roundRating(average), count);
    }

    // all feedbacks given by one traveler
    public Page<FeedbackOutput> getUserFeedbacks(final String userId, final Pageable pageable) {
        return feedbackRepository.findByUserId(userId, pageable)
                .map(FeedbackMapper::toFeedbackOutput);
    }

    public Page<FeedbackOutput> getAdminFeedbacks(final Pageable pageable) {
        return feedbackRepository.findAll(pageable)
                .map(FeedbackMapper::toFeedbackOutput);
    }

    public Map<String, Object> getAdminStats() {
        Double average = feedbackRepository.findAverageRating();
        List<Map<String, Object>> managers = feedbackRepository.findManagerRatingSummaries().stream()
                .map(row -> {
                    Map<String, Object> manager = new LinkedHashMap<>();
                    manager.put("manager_id", row[0]);
                    manager.put("average_rating", roundRating((Double) row[1]));
                    manager.put("count", row[2]);
                    return manager;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("average_rating", roundRating(average));
        result.put("count", feedbackRepository.count());
        result.put("managers", managers);
        return result;
    }

    // called when the account of the user is deleted
    @Transactional
    public void deleteUserFeedbacks(final String userId) {
        feedbackRepository.deleteByUserId(userId);
    }

    // 4.333 -> 4.3, and null (no feedback) -> 0
    private double roundRating(Double average) {
        if (average == null) {
            return 0;
        }

        return Math.round(average * 10) / 10.0;
    }

}
