package com.travelplan.mediaservice.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.mediaservice.dto.MediaDTO;
import com.travelplan.mediaservice.dto.MediaDTO.MediaOutput;
import com.travelplan.mediaservice.services.MediaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MEDIA_CREATE') and hasAuthority('TRAVEL_CREATE')")
    public ResponseEntity<List<MediaOutput>> uploadMedia(
            @Valid @ModelAttribute MediaDTO.MediaInput input,
            @AuthenticationPrincipal String currentUserId) {

        List<MediaOutput> savedMedia = mediaService.uploadAndSaveMedia(input.media_files(), currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedMedia);
    }

    @PostMapping("/verify")
    @PreAuthorize("hasAuthority('MEDIA_READ')")
    public ResponseEntity<List<String>> verifyMediaOwnership(
            @RequestBody List<String> mediaIds,
            @AuthenticationPrincipal String currentUserId) {

        List<String> verifiedMedia = mediaService.verifyAndGetMedia(mediaIds, currentUserId);
        return ResponseEntity.ok(verifiedMedia); 
    }
}
