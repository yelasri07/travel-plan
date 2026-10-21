package com.travelplan.mediaservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.travelplan.mediaservice.models.Media;

public interface MediaRepository extends JpaRepository<Media, String> {

    List<Media> findByIdInAndUserId(List<String> ids, String userId);

}