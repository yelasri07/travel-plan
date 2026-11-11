package com.travelplan.travelservice.services;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.travelservice.dto.TravelDTO.TravelInput;
import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
import com.travelplan.travelservice.exception.NotFoundException;
import com.travelplan.travelservice.mapper.TravelMapper;
import com.travelplan.travelservice.models.Activity;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.TravelRepository;
import com.travelplan.travelservice.restApi.MediaClient;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TravelService {

    private final TravelRepository travelRepository;
    private final DestinationService destinationService;
    private final ActivityService activityService;
    private final MediaClient mediaClient;

    @Transactional
    public TravelOutput createTravel(TravelInput input, String userId) {
        List<String> mediaUrl = input.media_ids() != null && !input.media_ids().isEmpty()
                ? verfiyMedia(input.media_ids())
                : List.of();

        Travel travel = Travel.builder()
                .title(input.title())
                .description(input.description())
                .startDate(input.start_date())
                .endDate(input.end_date())
                .transportationDetails(input.transportation_details())
                .price(input.price())
                .seats(input.seats())
                .userId(userId)
                .mediaUrl(mediaUrl)
                .build();

        Travel savedTravel = travelRepository.save(travel);
        List<Destination> savedDestinations = destinationService.createDestinations(input.destinations(), savedTravel);
        List<Activity> savedActivities = activityService.creatActivities(input.activities(), savedTravel);

        return TravelMapper.toTravelOutput(savedTravel, savedDestinations, savedActivities);
    }

    public Page<TravelOutput> getTravels(final Pageable pageable) {
        return this.travelRepository.findAll(pageable)
                .map(travel -> TravelMapper.toTravelOutput(travel, null, null));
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
        final List<String> mediaIds = travel.getMediaUrl().size() > 0
                ? input.media_ids().stream().filter(mediaId -> !travel.getMediaUrl().contains(mediaId)).toList()
                : input.media_ids();

        List<String> mediaUrl = mediaIds.size() > 0
                ? verfiyMedia(mediaIds)
                : new ArrayList<>();

        travel.setTitle(input.title());
        travel.setDescription(input.description());
        travel.setStartDate(input.start_date());
        travel.setEndDate(input.end_date());
        travel.setTransportationDetails(input.transportation_details());
        travel.setPrice(input.price());
        travel.setSeats(input.seats());

        input.media_ids().stream().forEach(media -> {
            if (travel.getMediaUrl().contains(media)) {
                mediaUrl.add(media);
            }
        });

        travel.setMediaUrl(mediaUrl);

        Travel updatedTravel = travelRepository.save(travel);

        destinationService.deleteDestinationsByTravelId(travelId);
        activityService.deleteActivitiesByTravelId(travelId);

        List<Destination> savedDestinations = destinationService.createDestinations(input.destinations(),
                updatedTravel);
        List<Activity> savedActivities = activityService.creatActivities(input.activities(), updatedTravel);

        return TravelMapper.toTravelOutput(updatedTravel, savedDestinations, savedActivities);
    }

    @Transactional
    public Map<String, String> verifyAndReserveTravel(final String travelId) {
        Travel travel = getTravelById(travelId);

        Instant reservationDeadline = travel.getStartDate().minus(1, ChronoUnit.DAYS);

        if (!Instant.now().isBefore(reservationDeadline)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Reservations are closed 24 hours before departure");
        }

        int updatedRows = travelRepository.reserveSeat(travelId);
        if (updatedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No available seats for this travel");
        }

        return Map.of(
                "message", "Travel seat reserved successfully",
                "travel_id", travel.getId(),
                "travel_price", travel.getPrice().toString());
    }

    @Transactional
    public void incrementTravelSeats(final String travelId) {
        int updatedRows = travelRepository.incrementSeats(travelId);
        if (updatedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Travel not found: " + travelId);
        }
    }

    // send a request to media service to verify is valid media
    private List<String> verfiyMedia(List<String> mediaIds) {
        return mediaClient.verifyMediaOwnership(mediaIds);
    }

}
