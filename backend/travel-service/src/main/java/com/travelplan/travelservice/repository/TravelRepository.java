package com.travelplan.travelservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.travelplan.travelservice.models.Travel;

public interface TravelRepository extends JpaRepository<Travel, String> {

    @Query(value = "SELECT t FROM Travel t WHERE t.userId = :userId")
    Page<Travel> findTravelsByUserId(String userId, Pageable pageable);

}
