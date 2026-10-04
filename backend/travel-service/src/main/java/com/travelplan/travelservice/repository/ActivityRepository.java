package com.travelplan.travelservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.travelservice.models.Activity;

public interface ActivityRepository extends JpaRepository<Activity, String> {
    
}
