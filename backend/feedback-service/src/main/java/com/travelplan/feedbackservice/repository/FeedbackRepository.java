package com.travelplan.feedbackservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.travelplan.feedbackservice.models.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback, String> {

    void deleteByUserId(String userId);

    Optional<Feedback> findByTravelIdAndUserId(String travelId, String userId);

    Page<Feedback> findByTravelId(String travelId, Pageable pageable);

    Page<Feedback> findByManagerId(String managerId, Pageable pageable);

    Page<Feedback> findByUserId(String userId, Pageable pageable);

    long countByTravelId(String travelId);

    long countByManagerId(String managerId);

    // returns null when there is no feedback yet
    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.travelId = :travelId")
    Double findAverageRatingByTravelId(@Param("travelId") String travelId);

    // returns null when there is no feedback yet
    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.managerId = :managerId")
    Double findAverageRatingByManagerId(@Param("managerId") String managerId);

    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double findAverageRating();

    @Query("SELECT f.managerId, AVG(f.rating), COUNT(f) FROM Feedback f GROUP BY f.managerId")
    List<Object[]> findManagerRatingSummaries();

}
