package com.travelplan.travelservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.travelplan.travelservice.models.Travel;

public interface TravelRepository extends JpaRepository<Travel, String> {

    @Modifying
    @Query("""
                UPDATE Travel t
                SET t.seats = t.seats - 1
                WHERE t.id = :travelId
                  AND t.seats > 0
            """)
    int reserveSeat(String travelId);

    @Modifying
    @Query("""
                UPDATE Travel t
                SET t.seats = t.seats + 1
                WHERE t.id = :travelId
            """)
    int incrementSeats(String travelId);

}
