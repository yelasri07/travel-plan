package com.travelplan.travelservice.services;

import java.util.List;

import org.springframework.stereotype.Service;

import com.travelplan.travelservice.dto.TravelDTO.TravelInput;
import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
import com.travelplan.travelservice.exception.NotFoundException;
import com.travelplan.travelservice.mapper.TravelMapper;
import com.travelplan.travelservice.models.Activity;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.TravelRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TravelService {

    private final TravelRepository travelRepository;
    private final DestinationService destinationService;
    private final ActivityService activityService;

    @Transactional
    public TravelOutput createTravel(TravelInput input, String userId) {
        Travel travel = Travel.builder()
                .title(input.title())
                .description(input.description())
                .startDate(input.start_date())
                .endDate(input.end_date())
                .transportationDetails(input.transportation_details())
                .userId(userId)
                .build();

        Travel savedTravel = travelRepository.save(travel);
        List<Destination> savedDestinations = destinationService.createDestinations(input.destinations(), savedTravel);
        List<Activity> savedActivities = activityService.creatActivities(input.activities(), savedTravel);

        return TravelMapper.toTravelOutput(savedTravel, savedDestinations, savedActivities);
    }

    public TravelOutput getTravel(final String travelId) {
        Travel travel = getTravelById(travelId);

        List<Destination> destinations = destinationService.getDestinationsByTravelId(travel.getId());
        List<Activity> activities = activityService.getActivitiesByTravelId(travel.getId());

        return TravelMapper.toTravelOutput(travel, destinations, activities);
    }

    public Travel getTravelById(final String travelId) {
        return travelRepository.findById(travelId)
                .orElseThrow(() -> new NotFoundException("Whoops! travel not found."));
    }

    public void deleteTravel(final String travelId) {
        travelRepository.deleteById(travelId);
    }

    @Transactional
    public TravelOutput updateTravel(String travelId, TravelInput input) {
        Travel travel = getTravelById(travelId);

        travel.setTitle(input.title());
        travel.setDescription(input.description());
        travel.setStartDate(input.start_date());
        travel.setEndDate(input.end_date());
        travel.setTransportationDetails(input.transportation_details());

        Travel updatedTravel = travelRepository.save(travel);

        destinationService.deleteDestinationsByTravelId(travelId);
        activityService.deleteActivitiesByTravelId(travelId);

        List<Destination> savedDestinations = destinationService.createDestinations(input.destinations(),
                updatedTravel);
        List<Activity> savedActivities = activityService.creatActivities(input.activities(), updatedTravel);

        return TravelMapper.toTravelOutput(updatedTravel, savedDestinations, savedActivities);
    }

}
