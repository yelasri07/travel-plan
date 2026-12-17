package com.travelplan.recommendationservice.controllers;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.recommendationservice.dto.RecommendedTravel;
import com.travelplan.recommendationservice.services.RecommendationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    // travels recommended for the logged in user
    @GetMapping("/me")
    @PreAuthorize("hasAuthority('TRAVEL_READ')")
    public List<RecommendedTravel> getMyRecommendations(@AuthenticationPrincipal String userId) {
        return recommendationService.getRecommendations(userId);
    }

}
