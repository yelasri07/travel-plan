// package com.travelplan.travelservice.services;

// import static org.assertj.core.api.Assertions.assertThat;
// import static org.assertj.core.api.Assertions.assertThatThrownBy;
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.ArgumentMatchers.eq;
// import static org.mockito.ArgumentMatchers.isNull;
// import static org.mockito.Mockito.*;

// import java.time.Instant;
// import java.util.List;
// import java.util.Optional;

// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Test;
// import org.junit.jupiter.api.extension.ExtendWith;
// import org.mockito.InjectMocks;
// import org.mockito.Mock;
// import org.mockito.junit.jupiter.MockitoExtension;

// import com.travelplan.travelservice.dto.TravelDTO.ActivityInput;
// import com.travelplan.travelservice.dto.TravelDTO.DestinationInput;
// import com.travelplan.travelservice.dto.TravelDTO.TravelInput;
// import com.travelplan.travelservice.dto.TravelDTO.TravelOutput;
// import com.travelplan.travelservice.exception.NotFoundException;
// import com.travelplan.travelservice.models.Activity;
// import com.travelplan.travelservice.models.Destination;
// import com.travelplan.travelservice.models.Travel;
// import com.travelplan.travelservice.repository.TravelRepository;
// import com.travelplan.travelservice.restApi.MediaClient;

// @ExtendWith(MockitoExtension.class)
// class TravelServiceTest {

//     @Mock
//     private TravelRepository travelRepository;

//     @Mock
//     private DestinationService destinationService;

//     @Mock
//     private ActivityService activityService;

//     @Mock
//     private MediaClient mediaClient;

//     @InjectMocks
//     private TravelService travelService;

//     @Test
//     @DisplayName("createTravel should save travel, related destinations, activities, and return TravelOutput")
//     void createTravel_withDestinationsAndActivities_shouldSaveAndReturnOutput() {
//         // Arrange
//         Instant startDate = Instant.now().plusSeconds(86400);
//         Instant endDate = Instant.now().plusSeconds(172800);
//         DestinationInput destinationInput = new DestinationInput("Kyoto", "Temples", "Ryokan");
//         ActivityInput activityInput = new ActivityInput("Tea Ceremony", "Traditional tea ceremony");

//         TravelInput travelInput = new TravelInput(
//                 "Japan Trip",
//                 "Trip to Kyoto",
//                 startDate,
//                 endDate,
//                 "Bullet Train",
//                 List.of(destinationInput),
//                 List.of(activityInput),
//                 List.of());

//         String userId = "user-123";

//         Travel savedTravel = Travel.builder()
//                 .id("travel-1")
//                 .title("Japan Trip")
//                 .description("Trip to Kyoto")
//                 .startDate(startDate)
//                 .endDate(endDate)
//                 .transportationDetails("Bullet Train")
//                 .userId(userId)
//                 .build();

//         Destination savedDestination = Destination.builder()
//                 .id("dest-1")
//                 .location("Kyoto")
//                 .description("Temples")
//                 .accommodation("Ryokan")
//                 .travel(savedTravel)
//                 .build();

//         Activity savedActivity = Activity.builder()
//                 .id("act-1")
//                 .title("Tea Ceremony")
//                 .description("Traditional tea ceremony")
//                 .travel(savedTravel)
//                 .build();

//         when(travelRepository.save(any(Travel.class))).thenReturn(savedTravel);
//         when(destinationService.createDestinations(travelInput.destinations(), savedTravel))
//                 .thenReturn(List.of(savedDestination));
//         when(activityService.creatActivities(travelInput.activities(), savedTravel))
//                 .thenReturn(List.of(savedActivity));

//         // Act
//         TravelOutput result = travelService.createTravel(travelInput, userId);

//         // Assert
//         assertThat(result).isNotNull();
//         assertThat(result.id()).isEqualTo("travel-1");
//         assertThat(result.title()).isEqualTo("Japan Trip");
//         assertThat(result.description()).isEqualTo("Trip to Kyoto");
//         assertThat(result.start_date()).isEqualTo(startDate);
//         assertThat(result.end_date()).isEqualTo(endDate);
//         assertThat(result.transportation_details()).isEqualTo("Bullet Train");
//         assertThat(result.user_id()).isEqualTo(userId);

//         assertThat(result.destinations()).hasSize(1);
//         assertThat(result.destinations().get(0).id()).isEqualTo("dest-1");
//         assertThat(result.destinations().get(0).location()).isEqualTo("Kyoto");

//         assertThat(result.activities()).hasSize(1);
//         assertThat(result.activities().get(0).id()).isEqualTo("act-1");
//         assertThat(result.activities().get(0).title()).isEqualTo("Tea Ceremony");

//         verify(travelRepository).save(any(Travel.class));
//         verify(destinationService).createDestinations(travelInput.destinations(), savedTravel);
//         verify(activityService).creatActivities(travelInput.activities(), savedTravel);
//     }

//     @Test
//     @DisplayName("createTravel should handle null destinations and activities gracefully")
//     void createTravel_withNullDestinationsAndActivities_shouldSaveAndReturnOutputWithEmptyLists() {
//         // Arrange
//         Instant startDate = Instant.now().plusSeconds(86400);
//         Instant endDate = Instant.now().plusSeconds(172800);
//         TravelInput travelInput = new TravelInput(
//                 "Solo Backpacking",
//                 "Exploring nature",
//                 startDate,
//                 endDate,
//                 "Bus",
//                 null,
//                 null,
//                 null);

//         String userId = "user-456";

//         Travel savedTravel = Travel.builder()
//                 .id("travel-2")
//                 .title("Solo Backpacking")
//                 .description("Exploring nature")
//                 .startDate(startDate)
//                 .endDate(endDate)
//                 .transportationDetails("Bus")
//                 .userId(userId)
//                 .build();

//         when(travelRepository.save(any(Travel.class))).thenReturn(savedTravel);
//         when(destinationService.createDestinations(isNull(), eq(savedTravel))).thenReturn(null);
//         when(activityService.creatActivities(isNull(), eq(savedTravel))).thenReturn(null);

//         // Act
//         TravelOutput result = travelService.createTravel(travelInput, userId);

//         // Assert
//         assertThat(result).isNotNull();
//         assertThat(result.id()).isEqualTo("travel-2");
//         assertThat(result.destinations()).isEmpty();
//         assertThat(result.activities()).isEmpty();

//         verify(travelRepository).save(any(Travel.class));
//         verify(destinationService).createDestinations(isNull(), eq(savedTravel));
//         verify(activityService).creatActivities(isNull(), eq(savedTravel));
//     }

//     @Test
//     @DisplayName("getTravel should return travel details with destinations and activities when travel exists")
//     void getTravel_whenTravelExists_shouldReturnTravelOutput() {
//         // Arrange
//         String travelId = "travel-1";
//         Travel travel = Travel.builder()
//                 .id(travelId)
//                 .title("Paris Vacation")
//                 .description("Sightseeing")
//                 .userId("user-100")
//                 .build();

//         Destination destination = Destination.builder()
//                 .id("dest-1")
//                 .location("Paris")
//                 .travel(travel)
//                 .build();

//         Activity activity = Activity.builder()
//                 .id("act-1")
//                 .title("Louvre Museum")
//                 .travel(travel)
//                 .build();

//         when(travelRepository.findById(travelId)).thenReturn(Optional.of(travel));
//         when(destinationService.getDestinationsByTravelId(travelId)).thenReturn(List.of(destination));
//         when(activityService.getActivitiesByTravelId(travelId)).thenReturn(List.of(activity));

//         // Act
//         TravelOutput result = travelService.getTravel(travelId);

//         // Assert
//         assertThat(result).isNotNull();
//         assertThat(result.id()).isEqualTo(travelId);
//         assertThat(result.title()).isEqualTo("Paris Vacation");
//         assertThat(result.destinations()).hasSize(1);
//         assertThat(result.destinations().get(0).location()).isEqualTo("Paris");
//         assertThat(result.activities()).hasSize(1);
//         assertThat(result.activities().get(0).title()).isEqualTo("Louvre Museum");

//         verify(travelRepository).findById(travelId);
//         verify(destinationService).getDestinationsByTravelId(travelId);
//         verify(activityService).getActivitiesByTravelId(travelId);
//     }

//     @Test
//     @DisplayName("getTravel should throw NotFoundException when travel does not exist")
//     void getTravel_whenTravelNotFound_shouldThrowNotFoundException() {
//         // Arrange
//         String travelId = "non-existent-id";
//         when(travelRepository.findById(travelId)).thenReturn(Optional.empty());

//         // Act & Assert
//         assertThatThrownBy(() -> travelService.getTravel(travelId))
//                 .isInstanceOf(NotFoundException.class)
//                 .hasMessage("Whoops! travel not found.");

//         verify(travelRepository).findById(travelId);
//         verifyNoInteractions(destinationService);
//         verifyNoInteractions(activityService);
//     }

//     @Test
//     @DisplayName("getTravelById should return travel when ID exists")
//     void getTravelById_whenFound_shouldReturnTravel() {
//         // Arrange
//         String travelId = "travel-1";
//         Travel travel = Travel.builder()
//                 .id(travelId)
//                 .title("Safari Adventure")
//                 .build();
//         when(travelRepository.findById(travelId)).thenReturn(Optional.of(travel));

//         // Act
//         Travel result = travelService.getTravelById(travelId);

//         // Assert
//         assertThat(result).isNotNull();
//         assertThat(result.getId()).isEqualTo(travelId);
//         assertThat(result.getTitle()).isEqualTo("Safari Adventure");
//         verify(travelRepository).findById(travelId);
//     }

//     @Test
//     @DisplayName("getTravelById should throw NotFoundException when travel not found")
//     void getTravelById_whenNotFound_shouldThrowNotFoundException() {
//         // Arrange
//         String travelId = "missing-id";
//         when(travelRepository.findById(travelId)).thenReturn(Optional.empty());

//         // Act & Assert
//         assertThatThrownBy(() -> travelService.getTravelById(travelId))
//                 .isInstanceOf(NotFoundException.class)
//                 .hasMessage("Whoops! travel not found.");

//         verify(travelRepository).findById(travelId);
//     }

//     @Test
//     @DisplayName("deleteTravel should invoke repository deleteById")
//     void deleteTravel_shouldInvokeRepositoryDeleteById() {
//         // Arrange
//         String travelId = "travel-1";
//         doNothing().when(travelRepository).deleteById(travelId);

//         // Act
//         travelService.deleteTravel(travelId);

//         // Assert
//         verify(travelRepository).deleteById(travelId);
//     }

//     @Test
//     @DisplayName("updateTravel should update travel fields, replace destinations and activities, and return updated output")
//     void updateTravel_whenTravelExists_shouldUpdateAndReturnTravelOutput() {
//         // Arrange
//         String travelId = "travel-1";
//         Travel existingTravel = Travel.builder()
//                 .id(travelId)
//                 .title("Old Title")
//                 .description("Old Desc")
//                 .startDate(Instant.now().plusSeconds(1000))
//                 .endDate(Instant.now().plusSeconds(5000))
//                 .transportationDetails("Old Details")
//                 .userId("user-1")
//                 .mediaUrl(List.of())
//                 .build();

//         Instant updatedStart = Instant.now().plusSeconds(86400);
//         Instant updatedEnd = Instant.now().plusSeconds(172800);
//         DestinationInput newDestInput = new DestinationInput("Rome", "Historical center", "Hotel Roma");
//         ActivityInput newActInput = new ActivityInput("Colosseum Visit", "Guided tour");
//         TravelInput updateInput = new TravelInput(
//                 "Updated Rome Trip",
//                 "Updated Description",
//                 updatedStart,
//                 updatedEnd,
//                 "Flight AZ100",
//                 List.of(newDestInput),
//                 List.of(newActInput),
//                 null);

//         Destination updatedDest = Destination.builder()
//                 .id("dest-new")
//                 .location("Rome")
//                 .description("Historical center")
//                 .accommodation("Hotel Roma")
//                 .travel(existingTravel)
//                 .build();

//         Activity updatedAct = Activity.builder()
//                 .id("act-new")
//                 .title("Colosseum Visit")
//                 .description("Guided tour")
//                 .travel(existingTravel)
//                 .build();

//         when(travelRepository.findById(travelId)).thenReturn(Optional.of(existingTravel));
//         when(travelRepository.save(existingTravel)).thenReturn(existingTravel);
//         doNothing().when(destinationService).deleteDestinationsByTravelId(travelId);
//         doNothing().when(activityService).deleteActivitiesByTravelId(travelId);
//         when(destinationService.createDestinations(updateInput.destinations(), existingTravel))
//                 .thenReturn(List.of(updatedDest));
//         when(activityService.creatActivities(updateInput.activities(), existingTravel))
//                 .thenReturn(List.of(updatedAct));

//         // Act
//         TravelOutput result = travelService.updateTravel(travelId, updateInput);

//         // Assert
//         assertThat(result).isNotNull();
//         assertThat(result.id()).isEqualTo(travelId);
//         assertThat(result.title()).isEqualTo("Updated Rome Trip");
//         assertThat(result.description()).isEqualTo("Updated Description");
//         assertThat(result.start_date()).isEqualTo(updatedStart);
//         assertThat(result.end_date()).isEqualTo(updatedEnd);
//         assertThat(result.transportation_details()).isEqualTo("Flight AZ100");

//         assertThat(result.destinations()).hasSize(1);
//         assertThat(result.destinations().get(0).location()).isEqualTo("Rome");

//         assertThat(result.activities()).hasSize(1);
//         assertThat(result.activities().get(0).title()).isEqualTo("Colosseum Visit");

//         verify(travelRepository).findById(travelId);
//         verify(travelRepository).save(existingTravel);
//         verify(destinationService).deleteDestinationsByTravelId(travelId);
//         verify(activityService).deleteActivitiesByTravelId(travelId);
//         verify(destinationService).createDestinations(updateInput.destinations(), existingTravel);
//         verify(activityService).creatActivities(updateInput.activities(), existingTravel);
//     }

//     @Test
//     @DisplayName("updateTravel should throw NotFoundException when travel does not exist")
//     void updateTravel_whenTravelNotFound_shouldThrowNotFoundException() {
//         // Arrange
//         String travelId = "missing-travel";
//         Instant startDate = Instant.now().plusSeconds(86400);
//         Instant endDate = Instant.now().plusSeconds(172800);
//         TravelInput updateInput = new TravelInput("Title", "Desc", startDate, endDate, "Train", null, null,
//                 null);

//         when(travelRepository.findById(travelId)).thenReturn(Optional.empty());

//         // Act & Assert
//         assertThatThrownBy(() -> travelService.updateTravel(travelId, updateInput))
//                 .isInstanceOf(NotFoundException.class)
//                 .hasMessage("Whoops! travel not found.");

//         verify(travelRepository).findById(travelId);
//         verify(travelRepository, never()).save(any());
//         verify(destinationService, never()).deleteDestinationsByTravelId(any());
//         verify(activityService, never()).deleteActivitiesByTravelId(any());
//         verify(destinationService, never()).createDestinations(any(), any());
//         verify(activityService, never()).creatActivities(any(), any());
//     }
// }
