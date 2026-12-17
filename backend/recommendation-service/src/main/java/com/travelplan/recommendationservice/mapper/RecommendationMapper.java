package com.travelplan.recommendationservice.mapper;

import java.time.Instant;
import java.util.List;

import com.travelplan.recommendationservice.dto.RecommendedTravel;
import com.travelplan.recommendationservice.models.TravelNode;

public class RecommendationMapper {

    public static RecommendedTravel toRecommendedTravel(TravelNode travel) {
        List<String> mediaUrl = travel.getMediaUrl() == null ? List.of() : travel.getMediaUrl();

        return RecommendedTravel.builder()
                .id(travel.getId())
                .title(travel.getTitle())
                .description(travel.getDescription())
                .price(travel.getPrice())
                .start_date(Instant.ofEpochMilli(travel.getStartDate()))
                .end_date(Instant.ofEpochMilli(travel.getEndDate()))
                .user_id(travel.getManagerId())
                .media_url(mediaUrl)
                // we only recommend travels that did not start yet
                .status("UPCOMING")
                .build();
    }

}
