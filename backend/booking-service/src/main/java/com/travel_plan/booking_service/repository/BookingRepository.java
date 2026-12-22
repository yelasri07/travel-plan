package com.travel_plan.booking_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travel_plan.booking_service.models.Booking;
import com.travel_plan.booking_service.models.enums.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, String> {

    List<Booking> findByUserIdAndStatus(String userId, BookingStatus status);

    void deleteByUserId(String userId);

    boolean existsByTravelIdAndUserIdAndStatus(String travelId, String userId, BookingStatus status);

    Optional<Booking> findByTravelIdAndUserId(String travelId, String userId);

    List<Booking> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Booking> findByTravelIdAndStatus(String travelId, BookingStatus status);

}