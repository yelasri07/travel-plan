package com.travelplan.travelservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.travelservice.models.Activity;

public interface ActivityRepository extends JpaRepository<Activity, String> {

    List<Activity> findByTravelId(String travelId);

    void deleteAllByTravelId(String travelId);

}
