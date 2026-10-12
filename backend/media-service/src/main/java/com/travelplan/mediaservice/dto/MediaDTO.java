package com.travelplan.mediaservice.dto;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.travelplan.mediaservice.validations.ValidMedia;

public class MediaDTO {

    public record MediaInput(
        @ValidMedia
        List<MultipartFile> media_files
    ) {}

    public record MediaOutput(
        String id,
        String url
    ) {
    }

}