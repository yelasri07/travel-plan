package com.travelplan.travelservice.repository;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.travelplan.travelservice.models.Travel;

public interface TravelRepository extends JpaRepository<Travel, String> {

    boolean existsByUserIdAndEndDateAfter(String userId, Instant date);

    @Query(value = "SELECT t FROM Travel t WHERE t.userId = :userId")
    Page<Travel> findTravelsByUserId(String userId, Pageable pageable);

}
