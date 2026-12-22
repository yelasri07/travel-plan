package com.travelplan.travelservice.services;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.travelservice.dto.TravelDTO.TravelInput;
import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
import com.travelplan.travelservice.exception.NotFoundException;
import com.travelplan.travelservice.kafka.TravelProducer;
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
    private final StringRedisTemplate redisTemplate;
    private final TravelProducer travelProducer;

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
                .userId(userId)
                .mediaUrl(mediaUrl)
                .build();

        Travel savedTravel = travelRepository.save(travel);
        List<Destination> savedDestinations = destinationService.createDestinations(input.destinations(), savedTravel);
        List<Activity> savedActivities = activityService.creatActivities(input.activities(), savedTravel);

        travelProducer.publishRecommendationTravelEvent(savedTravel, savedDestinations, savedActivities);

        return TravelMapper.toTravelOutput(savedTravel, savedDestinations, savedActivities);
    }

    public Page<TravelOutput> getTravels(final Pageable pageable) {
        return this.travelRepository.findAll(pageable)
                .map(travel -> TravelMapper.toTravelOutput(travel, null, null));
    }

    public Page<TravelOutput> getUserTravels(final Pageable pageable, final String userId) {
        return this.travelRepository.findTravelsByUserId(userId, pageable)
                .map(travel -> TravelMapper.toTravelOutput(travel, null, null));
    }

    public Map<String, Object> getStats() {
        List<Travel> travels = travelRepository.findAll();
        Instant now = Instant.now();
        long past = travels.stream().filter(travel -> travel.getStartDate().isBefore(now)).count();
        Map<String, Long> byManager = travels.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        travel -> travel.getUserId() == null ? "" : travel.getUserId(),
                        java.util.stream.Collectors.counting()));

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("total", travels.size());
        result.put("past", past);
        result.put("upcoming", travels.size() - past);
        result.put("by_manager", byManager);
        return result;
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
        if (hasPendingPaymentsOrBooking(travelId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete this travel because it has pending payments or booking.");
        }

        Travel travel = getTravelById(travelId);
        if (isCompletedTravel(travel.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cannot delete a completed travel");
        }

        travelRepository.delete(travel);
        travelProducer.publishRefundEvent(travelId);
        travelProducer.publishRecommendationTravelDeletionEvent(travelId);
    }

    @Transactional
    public TravelOutput updateTravel(String travelId, TravelInput input) {
        Travel travel = getTravelById(travelId);
        if (isCompletedTravel(travel.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cannot update a completed travel, create a new one");
        }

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

        travelProducer.publishRecommendationTravelEvent(updatedTravel, savedDestinations, savedActivities);

        return TravelMapper.toTravelOutput(updatedTravel, savedDestinations, savedActivities);
    }

    public Map<String, String> verifyAndReserveTravel(final String travelId) {
        Travel travel = getTravelById(travelId);

        Instant reservationDeadline = travel.getStartDate().minus(1, ChronoUnit.DAYS);

        if (!Instant.now().isBefore(reservationDeadline)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Reservations are closed 24 hours before departure");
        }

        return Map.of(
                "message", "Travel seat reserved successfully",
                "travel_id", travel.getId(),
                "travel_user_id", travel.getUserId(),
                "travel_price", travel.getPrice().toString());
    }

    public List<String> getTravelByIds(List<String> ids) {
        return travelRepository.findAllById(ids)
                .stream()
                .filter(travel -> isCompletedTravel(travel.getStartDate()))
                .map(Travel::getId)
                .toList();
    }

    // true when the manager still has a travel that is not finished
    public boolean hasUnfinishedTravels(final String userId) {
        return travelRepository.existsByUserIdAndEndDateAfter(userId, Instant.now());
    }

    // send a request to media service to verify is valid media
    private List<String> verfiyMedia(List<String> mediaIds) {
        return mediaClient.verifyMediaOwnership(mediaIds);
    }

    private boolean hasPendingPaymentsOrBooking(String travelId) {
        String paymentPattern = "payment:" + travelId + ":*";
        String seatPattern = "seat:" + travelId + ":*";

        ScanOptions paymentOptions = ScanOptions.scanOptions()
                .match(paymentPattern)
                .count(100)
                .build();

        ScanOptions seatOptions = ScanOptions.scanOptions()
                .match(seatPattern)
                .count(100)
                .build();

        try (Cursor<String> cursor = redisTemplate.scan(paymentOptions)) {
            if (cursor.hasNext()) {
                return true;
            }
        }

        try (Cursor<String> cursor = redisTemplate.scan(seatOptions)) {
            return cursor.hasNext();
        }
    }

    private boolean isCompletedTravel(Instant travelStartDate) {
        Instant now = Instant.now();
        return travelStartDate.isBefore(now);
    }

}
