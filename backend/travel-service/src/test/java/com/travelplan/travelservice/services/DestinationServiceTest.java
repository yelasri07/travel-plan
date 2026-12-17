package com.travelplan.travelservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import com.travelplan.travelservice.dto.TravelDTO.DestinationInput;
import com.travelplan.travelservice.exception.BadRequestException;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.DestinationRepository;

@ExtendWith(MockitoExtension.class)
class DestinationServiceTest {

    @Mock
    private DestinationRepository destinationRepository;

    @InjectMocks
    private DestinationService destinationService;

    @Test
    @DisplayName("createDestinations should map inputs and save destinations when input list is not empty")
    void createDestinations_withValidInputs_shouldSaveAndReturnDestinations() {
        // Arrange
        Travel travel = Travel.builder()
                .id("travel-1")
                .title("Trip to Japan")
                .build();

        DestinationInput input1 = new DestinationInput("Tokyo", "Japan", "City exploring", "Hotel Ginza");
        DestinationInput input2 = new DestinationInput("Kyoto", "Japan", "Temples and shrines", "Ryokan Kyoto");
        List<DestinationInput> destinationInputs = List.of(input1, input2);

        Destination savedDest1 = Destination.builder()
                .id("dest-1")
                .location("Tokyo")
                .description("City exploring")
                .accommodation("Hotel Ginza")
                .travel(travel)
                .build();

        Destination savedDest2 = Destination.builder()
                .id("dest-2")
                .location("Kyoto")
                .description("Temples and shrines")
                .accommodation("Ryokan Kyoto")
                .travel(travel)
                .build();

        when(destinationRepository.saveAll(anyList())).thenReturn(List.of(savedDest1, savedDest2));

        // Act
        List<Destination> result = destinationService.createDestinations(destinationInputs, travel);

        // Assert
        assertThat(result)
                .isNotNull()
                .hasSize(2)
                .extracting(Destination::getLocation)
                .containsExactly("Tokyo", "Kyoto");
        assertThat(result)
                .extracting(Destination::getTravel)
                .containsOnly(travel);

        verify(destinationRepository).saveAll(argThat(list -> {
            List<Destination> dests = (List<Destination>) list;
            return dests.size() == 2 &&
                    dests.get(0).getLocation().equals("Tokyo") &&
                    dests.get(0).getTravel().equals(travel) &&
                    dests.get(1).getLocation().equals("Kyoto") &&
                    dests.get(1).getTravel().equals(travel);
        }));
    }

    @Test
    @DisplayName("createDestinations should throw BadRequestException when country is not in the list")
    void createDestinations_withUnknownCountry_shouldThrowBadRequest() {
        // Arrange
        Travel travel = Travel.builder().id("travel-1").build();
        DestinationInput input = new DestinationInput("Atlantis city", "Atlantis", "Lost city", "Hotel");

        // Act + Assert
        assertThatThrownBy(() -> destinationService.createDestinations(List.of(input), travel))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Unknown country: Atlantis");

        verifyNoInteractions(destinationRepository);
    }

    @Test
    @DisplayName("createDestinations should return null when input list is null")
    void createDestinations_withNullInputs_shouldReturnNull() {
        // Arrange
        Travel travel = Travel.builder().id("travel-1").build();

        // Act
        List<Destination> result = destinationService.createDestinations(null, travel);

        // Assert
        assertThat(result).isNull();
        verifyNoInteractions(destinationRepository);
    }

    @Test
    @DisplayName("createDestinations should return null when input list is empty")
    void createDestinations_withEmptyInputs_shouldReturnNull() {
        // Arrange
        Travel travel = Travel.builder().id("travel-1").build();

        // Act
        List<Destination> result = destinationService.createDestinations(Collections.emptyList(), travel);

        // Assert
        assertThat(result).isNull();
        verifyNoInteractions(destinationRepository);
    }

    @Test
    @DisplayName("getDestinationsByTravelId should return destinations associated with the given travel ID")
    void getDestinationsByTravelId_whenFound_shouldReturnDestinations() {
        // Arrange
        String travelId = "travel-1";
        Destination dest = Destination.builder()
                .id("dest-1")
                .location("Rome")
                .build();
        when(destinationRepository.findByTravelId(travelId)).thenReturn(List.of(dest));

        // Act
        List<Destination> result = destinationService.getDestinationsByTravelId(travelId);

        // Assert
        assertThat(result)
                .isNotNull()
                .hasSize(1)
                .first()
                .extracting(Destination::getId, Destination::getLocation)
                .containsExactly("dest-1", "Rome");
                
        verify(destinationRepository).findByTravelId(travelId);
    }

    @Test
    @DisplayName("getDestinationsByTravelId should return empty list when no destinations found")
    void getDestinationsByTravelId_whenNoneFound_shouldReturnEmptyList() {
        // Arrange
        String travelId = "travel-unknown";
        when(destinationRepository.findByTravelId(travelId)).thenReturn(Collections.emptyList());

        // Act
        List<Destination> result = destinationService.getDestinationsByTravelId(travelId);

        // Assert
        assertThat(result).isEmpty();
        verify(destinationRepository).findByTravelId(travelId);
    }

    @Test
    @DisplayName("deleteDestinationsByTravelId should invoke repository deleteAllByTravelId")
    void deleteDestinationsByTravelId_shouldInvokeRepositoryDelete() {
        // Arrange
        String travelId = "travel-1";
        doNothing().when(destinationRepository).deleteAllByTravelId(travelId);

        // Act
        destinationService.deleteDestinationsByTravelId(travelId);

        // Assert
        verify(destinationRepository).deleteAllByTravelId(travelId);
    }
}
