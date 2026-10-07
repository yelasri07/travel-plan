package com.travelplan.travelservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.travelservice.models.Destination;

public interface DestinationRepository extends JpaRepository<Destination, String> {

    List<Destination> findByTravelId(String travelId);

    void deleteAllByTravelId(String travelId);

}
