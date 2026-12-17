package com.travelplan.travelservice.mapper;

import java.util.List;
import java.time.Instant;
import java.util.Collections;

import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
import com.travelplan.travelservice.dto.TravelDTO.DestinationOutput;
import com.travelplan.travelservice.dto.TravelDTO.ActivityOutput;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.models.enums.TravelStatus;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Activity;

public class TravelMapper {

    public static TravelOutput toTravelOutput(Travel travel, List<Destination> destinations,
            List<Activity> activities) {

        List<DestinationOutput> destinationOutputs = destinations == null ? Collections.emptyList()
                : destinations.stream()
                        .map(d -> DestinationOutput.builder()
                                .id(d.getId())
                                .location(d.getLocation())
                                .country(d.getCountry())
                                .description(d.getDescription())
                                .accommodation(d.getAccommodation())
                                .build())
                        .toList();

        List<ActivityOutput> activityOutputs = activities == null ? Collections.emptyList()
                : activities.stream()
                        .map(a -> ActivityOutput.builder()
                                .id(a.getId())
                                .title(a.getTitle())
                                .description(a.getDescription())
                                .build())
                        .toList();

        Instant now = Instant.now();
        TravelStatus computedStatus = (travel.getStartDate() != null && !travel.getStartDate().isAfter(now))
                ? TravelStatus.COMPLETED
                : TravelStatus.UPCOMING;

        return TravelOutput.builder()
                .id(travel.getId())
                .title(travel.getTitle())
                .description(travel.getDescription())
                .start_date(travel.getStartDate())
                .end_date(travel.getEndDate())
                .transportation_details(travel.getTransportationDetails())
                .price(travel.getPrice())
                .user_id(travel.getUserId())
                .destinations(destinationOutputs)
                .activities(activityOutputs)
                .created_at(travel.getCreatedAt())
                .updated_at(travel.getUpdatedAt())
                .media_url(travel.getMediaUrl())
                .status(computedStatus)
                .build();
    }
}