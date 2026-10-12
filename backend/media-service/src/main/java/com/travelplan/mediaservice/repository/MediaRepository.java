package com.travelplan.mediaservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.mediaservice.models.Media;

public interface MediaRepository extends JpaRepository<Media, String> {

}