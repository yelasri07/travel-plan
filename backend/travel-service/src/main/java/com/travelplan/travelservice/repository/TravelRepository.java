package com.travelplan.travelservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.travelservice.models.Travel;

public interface TravelRepository extends JpaRepository<Travel, String> {
    
}
