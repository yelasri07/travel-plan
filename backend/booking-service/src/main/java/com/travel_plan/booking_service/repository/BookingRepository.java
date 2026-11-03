package com.travel_plan.booking_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travel_plan.booking_service.models.Booking;

public interface BookingRepository extends JpaRepository<Booking, String> {

    boolean existsByTravelIdAndUserId(String travelId, String userId);

}