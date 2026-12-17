package com.travelplan.travelservice.services;

import java.util.List;

import org.springframework.stereotype.Service;

import com.travelplan.travelservice.constants.Countries;
import com.travelplan.travelservice.dto.TravelDTO.DestinationInput;
import com.travelplan.travelservice.exception.BadRequestException;
import com.travelplan.travelservice.models.Destination;
import com.travelplan.travelservice.models.Travel;
import com.travelplan.travelservice.repository.DestinationRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class DestinationService {
    
    private final DestinationRepository destinationRepository;

    public List<Destination> createDestinations(final List<DestinationInput> destinationsInput, final Travel savedTravel) {
        List<Destination> savedDestinations = null;
        if (destinationsInput != null && !destinationsInput.isEmpty()) {
            // every country must be one of the names in the Countries list
            for (DestinationInput destInput : destinationsInput) {
                if (!Countries.NAMES.contains(destInput.country())) {
                    throw new BadRequestException("Unknown country: " + destInput.country());
                }
            }

            List<Destination> destinations = destinationsInput.stream()
                    .map(destInput -> Destination.builder()
                            .location(destInput.location())
                            .country(destInput.country())
                            .description(destInput.description())
                            .accommodation(destInput.accommodation())
                            .travel(savedTravel)
                            .build())
                    .toList();
            savedDestinations = destinationRepository.saveAll(destinations);
        }

        return savedDestinations;
    }

    public List<Destination> getDestinationsByTravelId(final String travelId) {
        return destinationRepository.findByTravelId(travelId);
    }

    public void deleteDestinationsByTravelId(final String travelId) {
        destinationRepository.deleteAllByTravelId(travelId);
    }

}
