package com.travelplan.recommendationservice.services;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

import com.travelplan.recommendationservice.dto.EventDTO.BookingEvent;
import com.travelplan.recommendationservice.dto.EventDTO.FeedbackEvent;
import com.travelplan.recommendationservice.dto.EventDTO.TravelEvent;
import com.travelplan.recommendationservice.repository.TravelNodeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final TravelNodeRepository travelNodeRepository;

    public void saveTravel(final TravelEvent event) {
        List<String> countries = event.countries() == null ? List.of() : event.countries();
        List<String> mediaUrl = event.media_url() == null ? List.of() : event.media_url();

        travelNodeRepository.saveTravel(
                event.id(),
                event.title(),
                event.description(),
                event.price().doubleValue(),
                event.start_date().toEpochMilli(),
                event.end_date().toEpochMilli(),
                event.user_id(),
                mediaUrl,
                getPriceRange(event.price()),
                getDurationRange(event.start_date(), event.end_date()),
                countries);
    }

    public void deleteTravel(final String travelId) {
        travelNodeRepository.deleteTravel(travelId);
    }

    public void saveUser(final String userId) {
        travelNodeRepository.saveUser(userId);
    }

    public void saveBooking(final BookingEvent event) {
        travelNodeRepository.saveBooking(event.user_id(), event.travel_id());
    }

    public void deleteBooking(final BookingEvent event) {
        travelNodeRepository.deleteBooking(event.user_id(), event.travel_id());
    }

    public void saveRating(final FeedbackEvent event) {
        int rating = Integer.parseInt(event.rating());
        travelNodeRepository.saveRating(event.user_id(), event.travel_id(), rating);
    }

    // CHEAP: under 500$, MEDIUM: 500$ to 1500$, EXPENSIVE: over 1500$
    public String getPriceRange(final BigDecimal price) {
        if (price.compareTo(new BigDecimal("500")) < 0) {
            return "CHEAP";
        }
        if (price.compareTo(new BigDecimal("1500")) <= 0) {
            return "MEDIUM";
        }
        return "EXPENSIVE";
    }

    // SHORT: 1 to 3 days, MEDIUM: 4 to 7 days, LONG: 8 days or more
    // days are rounded up, like the frontend durationDays pipe
    public String getDurationRange(final Instant startDate, final Instant endDate) {
        long millis = Duration.between(startDate, endDate).toMillis();
        long days = (long) Math.ceil(millis / (1000.0 * 60 * 60 * 24));

        if (days <= 3) {
            return "SHORT";
        }
        if (days <= 7) {
            return "MEDIUM";
        }
        return "LONG";
    }

}
