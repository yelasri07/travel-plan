package com.travelplan.feedbackservice.services;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackInput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackOutput;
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

}
