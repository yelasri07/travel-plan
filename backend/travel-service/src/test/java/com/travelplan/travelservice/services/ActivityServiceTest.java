package com.travelplan.travelservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.travelplan.travelservice.dto.TravelDTO.ActivityInput;
import com.travelplan.travelservice.models.Activity;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.ActivityRepository;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityRepository activityRepository;

    @InjectMocks
    private ActivityService activityService;

    @Test
    @DisplayName("creatActivities should map inputs and save activities when input list is not empty")
    void creatActivities_withValidInputs_shouldSaveAndReturnActivities() {
        // Arrange
        Travel travel = Travel.builder()
                .id("travel-1")
                .title("European Tour")
                .build();

        ActivityInput input1 = new ActivityInput("Scuba Diving", "Explore coral reefs");
        ActivityInput input2 = new ActivityInput("Hiking", "Mountain trail hiking");
        List<ActivityInput> activityInputs = List.of(input1, input2);

        Activity savedAct1 = Activity.builder()
                .id("act-1")
                .title("Scuba Diving")
                .description("Explore coral reefs")
                .travel(travel)
                .build();

        Activity savedAct2 = Activity.builder()
                .id("act-2")
                .title("Hiking")
                .description("Mountain trail hiking")
                .travel(travel)
                .build();

        when(activityRepository.saveAll(anyList())).thenReturn(List.of(savedAct1, savedAct2));

        // Act
        List<Activity> result = activityService.creatActivities(activityInputs, travel);

        // Assert
        assertThat(result)
                .isNotNull()
                .hasSize(2)
                .extracting(Activity::getTitle)
                .containsExactly("Scuba Diving", "Hiking");
        assertThat(result)
                .extracting(Activity::getTravel)
                .containsOnly(travel);

        verify(activityRepository).saveAll(argThat(list -> {
            List<Activity> acts = (List<Activity>) list;
            return acts.size() == 2 &&
                    acts.get(0).getTitle().equals("Scuba Diving") &&
                    acts.get(0).getTravel().equals(travel) &&
                    acts.get(1).getTitle().equals("Hiking") &&
                    acts.get(1).getTravel().equals(travel);
        }));
    }

    @Test
    @DisplayName("creatActivities should return null when input list is null")
    void creatActivities_withNullInputs_shouldReturnNull() {
        // Arrange
        Travel travel = Travel.builder().id("travel-1").build();

        // Act
        List<Activity> result = activityService.creatActivities(null, travel);

        // Assert
        assertThat(result).isNull();
        verifyNoInteractions(activityRepository);
    }

    @Test
    @DisplayName("creatActivities should return null when input list is empty")
    void creatActivities_withEmptyInputs_shouldReturnNull() {
        // Arrange
        Travel travel = Travel.builder().id("travel-1").build();

        // Act
        List<Activity> result = activityService.creatActivities(Collections.emptyList(), travel);

        // Assert
        assertThat(result).isNull();
        verifyNoInteractions(activityRepository);
    }

    @Test
    @DisplayName("getActivitiesByTravelId should return activities associated with the given travel ID")
    void getActivitiesByTravelId_whenFound_shouldReturnActivities() {
        // Arrange
        String travelId = "travel-1";
        Activity act = Activity.builder()
                .id("act-1")
                .title("Museum Tour")
                .description("Guided tour")
                .build();
        when(activityRepository.findByTravelId(travelId)).thenReturn(List.of(act));

        // Act
        List<Activity> result = activityService.getActivitiesByTravelId(travelId);

        // Assert
        assertThat(result)
                .isNotNull()
                .hasSize(1)
                .first()
                .extracting(Activity::getId, Activity::getTitle)
                .containsExactly("act-1", "Museum Tour");

        verify(activityRepository).findByTravelId(travelId);
    }

    @Test
    @DisplayName("getActivitiesByTravelId should return empty list when no activities found")
    void getActivitiesByTravelId_whenNoneFound_shouldReturnEmptyList() {
        // Arrange
        String travelId = "travel-unknown";
        when(activityRepository.findByTravelId(travelId)).thenReturn(Collections.emptyList());

        // Act
        List<Activity> result = activityService.getActivitiesByTravelId(travelId);

        // Assert
        assertThat(result).isEmpty();
        verify(activityRepository).findByTravelId(travelId);
    }

    @Test
    @DisplayName("deleteActivitiesByTravelId should invoke repository deleteAllByTravelId")
    void deleteActivitiesByTravelId_shouldInvokeRepositoryDelete() {
        // Arrange
        String travelId = "travel-1";
        doNothing().when(activityRepository).deleteAllByTravelId(travelId);

        // Act
        activityService.deleteActivitiesByTravelId(travelId);

        // Assert
        verify(activityRepository).deleteAllByTravelId(travelId);
    }
}
