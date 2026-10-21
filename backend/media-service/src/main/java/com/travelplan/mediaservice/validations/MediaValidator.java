package com.travelplan.mediaservice.validations;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public class MediaValidator implements ConstraintValidator<ValidMedia, List<MultipartFile>> {

    private static final int MAX_FILES = 6;
    private static final long MAX_FILE_SIZE = 2 * 1024 * 1024; // 2MB in bytes
    private static final List<String> ALLOWED_MIME_TYPES = List.of(
            "image/jpeg",
            "image/png",
            "image/webp");

    private final Tika tika = new Tika();

    @Override
    public boolean isValid(List<MultipartFile> files, ConstraintValidatorContext context) {
        if (files == null || files.isEmpty()) {
            return true;
        }

        if (files.size() > MAX_FILES) {
            setCustomMessage(context, "You can only upload a maximum of " + MAX_FILES + " files.");
            return false;
        }

        for (MultipartFile file : files) {
            if (file.getSize() > MAX_FILE_SIZE) {
                setCustomMessage(context, "File '" + file.getOriginalFilename() + "' exceeds the 2MB limit.");
                return false;
            }

            try {
                String detectedType = tika.detect(file.getInputStream());
                if (!ALLOWED_MIME_TYPES.contains(detectedType)) {
                    setCustomMessage(context, "File '" + file.getOriginalFilename() + "' is an invalid type: "
                            + detectedType + ". Only JPEG, PNG, and WEBP are allowed.");
                    return false;
                }
            } catch (IOException e) {
                setCustomMessage(context, "Failed to analyze file: " + file.getOriginalFilename());
                return false;
            }
        }

        return true;
    }

    private void setCustomMessage(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}