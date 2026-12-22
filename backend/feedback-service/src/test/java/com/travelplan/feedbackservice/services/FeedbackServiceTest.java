package com.travelplan.feedbackservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackInput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.FeedbackOutput;
import com.travelplan.feedbackservice.dto.FeedbackDTO.RatingSummary;
import com.travelplan.feedbackservice.dto.TravelDTO;
import com.travelplan.feedbackservice.dto.UserDTO;
import com.travelplan.feedbackservice.kafka.FeedbackProducer;
import com.travelplan.feedbackservice.models.Feedback;
import com.travelplan.feedbackservice.repository.FeedbackRepository;
import com.travelplan.feedbackservice.restApi.BookingClient;
import com.travelplan.feedbackservice.restApi.TravelClient;
import com.travelplan.feedbackservice.restApi.UserClient;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private TravelClient travelClient;

    @Mock
    private BookingClient bookingClient;

    @Mock
    private UserClient userClient;

    @Mock
    private FeedbackProducer feedbackProducer;

    @InjectMocks
    private FeedbackService feedbackService;

    private final Instant yesterday = Instant.now().minus(1, ChronoUnit.DAYS);
    private final Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);

    @Test
    @DisplayName("saveFeedback should throw BAD_REQUEST when the travel is not finished")
    void saveFeedback_travelNotEnded_shouldThrowBadRequest() {
        // Arrange
        when(travelClient.getById("travel-1", "")).thenReturn(new TravelDTO("travel-1", tomorrow, "manager-1"));

        // Act + Assert
        assertThatThrownBy(() -> feedbackService.saveFeedback("travel-1", "user-1", new FeedbackInput(5, "Great")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bookingClient, feedbackRepository, feedbackProducer);
    }

    @Test
    @DisplayName("saveFeedback should throw FORBIDDEN when the user has no completed booking")
    void saveFeedback_notBooked_shouldThrowForbidden() {
        // Arrange
        when(travelClient.getById("travel-1", "")).thenReturn(new TravelDTO("travel-1", yesterday, "manager-1"));
        when(bookingClient.checkUserBooking("travel-1")).thenReturn(Map.of("status", ""));

        // Act + Assert
        assertThatThrownBy(() -> feedbackService.saveFeedback("travel-1", "user-1", new FeedbackInput(5, "Great")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verifyNoInteractions(feedbackRepository, feedbackProducer);
    }

    @Test
    @DisplayName("saveFeedback should create a new feedback and publish a kafka event")
    void saveFeedback_firstTime_shouldSaveAndPublish() {
        // Arrange
        when(travelClient.getById("travel-1", "")).thenReturn(new TravelDTO("travel-1", yesterday, "manager-1"));
        when(bookingClient.checkUserBooking("travel-1")).thenReturn(Map.of("status", "COMPLETED"));
        when(feedbackRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.empty());
        when(userClient.getById("user-1")).thenReturn(new UserDTO("user-1", "hamza"));
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        FeedbackOutput result = feedbackService.saveFeedback("travel-1", "user-1", new FeedbackInput(4, "Nice trip"));

        // Assert
        assertThat(result.rating()).isEqualTo(4);
        assertThat(result.comment()).isEqualTo("Nice trip");
        assertThat(result.username()).isEqualTo("hamza");
        assertThat(result.manager_id()).isEqualTo("manager-1");

        verify(feedbackProducer).publishFeedbackEvent(Map.of(
                "user_id", "user-1",
                "travel_id", "travel-1",
                "rating", "4"));
    }

    @Test
    @DisplayName("saveFeedback should update the old feedback instead of creating a second one")
    void saveFeedback_secondTime_shouldUpdateOldFeedback() {
        // Arrange
        Feedback oldFeedback = Feedback.builder()
                .id("feedback-1")
                .travelId("travel-1")
                .userId("user-1")
                .rating(2)
                .comment("Bad")
                .build();

        when(travelClient.getById("travel-1", "")).thenReturn(new TravelDTO("travel-1", yesterday, "manager-1"));
        when(bookingClient.checkUserBooking("travel-1")).thenReturn(Map.of("status", "COMPLETED"));
        when(feedbackRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.of(oldFeedback));
        when(userClient.getById("user-1")).thenReturn(new UserDTO("user-1", "hamza"));
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        FeedbackOutput result = feedbackService.saveFeedback("travel-1", "user-1", new FeedbackInput(5, "Better now"));

        // Assert
        assertThat(result.id()).isEqualTo("feedback-1");
        assertThat(result.rating()).isEqualTo(5);
        assertThat(result.comment()).isEqualTo("Better now");
    }

    @Test
    @DisplayName("getMyFeedback should return null when the user gave no feedback")
    void getMyFeedback_none_shouldReturnNull() {
        // Arrange
        when(feedbackRepository.findByTravelIdAndUserId("travel-1", "user-1")).thenReturn(Optional.empty());

        // Act
        FeedbackOutput result = feedbackService.getMyFeedback("travel-1", "user-1");

        // Assert
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getTravelRatingSummary should return 0 when there is no feedback")
    void getTravelRatingSummary_noFeedback_shouldReturnZero() {
        // Arrange
        when(feedbackRepository.findAverageRatingByTravelId("travel-1")).thenReturn(null);
        when(feedbackRepository.countByTravelId("travel-1")).thenReturn(0L);

        // Act
        RatingSummary result = feedbackService.getTravelRatingSummary("travel-1");

        // Assert
        assertThat(result.average_rating()).isEqualTo(0);
        assertThat(result.count()).isEqualTo(0);
    }

    @Test
    @DisplayName("getManagerRatingSummary should round the average to one decimal")
    void getManagerRatingSummary_shouldRoundAverage() {
        // Arrange
        when(feedbackRepository.findAverageRatingByManagerId("manager-1")).thenReturn(4.3333);
        when(feedbackRepository.countByManagerId("manager-1")).thenReturn(3L);

        // Act
        RatingSummary result = feedbackService.getManagerRatingSummary("manager-1");

        // Assert
        assertThat(result.average_rating()).isEqualTo(4.3);
        assertThat(result.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("deleteUserFeedbacks should delete all the feedbacks of the user")
    void deleteUserFeedbacks_shouldDeleteByUserId() {
        // Act
        feedbackService.deleteUserFeedbacks("user-1");

        // Assert
        verify(feedbackRepository).deleteByUserId("user-1");
    }
}
