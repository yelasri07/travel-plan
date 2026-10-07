package com.travelplan.travelservice.services;

import java.util.List;

import org.springframework.stereotype.Service;

import com.travelplan.travelservice.dto.TravelDTO.ActivityInput;
import com.travelplan.travelservice.models.Activity;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.ActivityRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;

    public List<Activity> creatActivities(final List<ActivityInput> activityInputs, final Travel savedTravel) {
        List<Activity> savedActivities = null;
        if (activityInputs != null && !activityInputs.isEmpty()) {
            List<Activity> activities = activityInputs.stream()
                    .map(actInput -> Activity.builder()
                            .title(actInput.title())
                            .description(actInput.description())
                            .travel(savedTravel)
                            .build())
                    .toList();
            savedActivities = activityRepository.saveAll(activities);
        }

        return savedActivities;
    }

    public List<Activity> getActivitiesByTravelId(final String travelId) {
        return activityRepository.findByTravelId(travelId);
    }

    public void deleteActivitiesByTravelId(final String travelId) {
        activityRepository.deleteAllByTravelId(travelId);
    }

}
