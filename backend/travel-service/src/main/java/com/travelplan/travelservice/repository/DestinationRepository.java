package com.travelplan.travelservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.travelservice.models.Destination;

public interface DestinationRepository extends JpaRepository<Destination, String> {
    
}
