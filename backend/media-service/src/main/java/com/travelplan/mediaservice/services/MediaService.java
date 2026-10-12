package com.travelplan.mediaservice.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.travelplan.mediaservice.dto.MediaDTO.MediaOutput;
import com.travelplan.mediaservice.models.Media;
import com.travelplan.mediaservice.models.enums.MediaStatus;
import com.travelplan.mediaservice.repository.MediaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class MediaService {

    private final Cloudinary cloudinary;
    private final MediaRepository mediaRepository;

    public List<MediaOutput> uploadAndSaveMedia(List<MultipartFile> files, String userId) {
        List<MediaOutput> responses = new ArrayList<>();
        List<Media> mediaEntitiesToSave = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                var uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.emptyMap());
                String fileUrl = uploadResult.get("secure_url").toString();

                Media media = Media.builder()
                        .url(fileUrl)
                        .status(MediaStatus.PENDING)
                        .userId(userId)
                        .build();

                mediaEntitiesToSave.add(media);
            } catch (IOException e) {
                log.error("Failed to upload file to Cloudinary: {}", file.getOriginalFilename(), e);
                throw new RuntimeException("Failed to upload media file: " + file.getOriginalFilename());
            }
        }

        List<Media> savedMedias = mediaRepository.saveAll(mediaEntitiesToSave);

        for (Media savedMedia : savedMedias) {
            responses.add(MediaOutput.builder().id(savedMedia.getId()).url(savedMedia.getUrl()).build());
        }

        return responses;
    }

    public List<String> verifyAndGetMedia(List<String> mediaIds, String userId) {
        if (mediaIds == null || mediaIds.isEmpty()) {
            return List.of();
        }

        List<String> uniqueMediaIds = mediaIds.stream().distinct().toList();
        List<Media> ownedMedia = mediaRepository.findByIdInAndUserId(uniqueMediaIds, userId);

        if (ownedMedia.size() != uniqueMediaIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "One or more media items are invalid or not owned by this user.");
        }

        return ownedMedia.stream()
                .map(media -> media.getUrl())
                .toList();
    }

}
