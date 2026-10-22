package com.travelplan.mediaservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.cloudinary.utils.ObjectUtils;
import com.travelplan.mediaservice.dto.MediaDTO.MediaOutput;
import com.travelplan.mediaservice.models.Media;
import com.travelplan.mediaservice.models.enums.MediaStatus;
import com.travelplan.mediaservice.repository.MediaRepository;

@ExtendWith(MockitoExtension.class)
class MediaServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private MediaRepository mediaRepository;

    @Mock
    private Uploader uploader;

    @InjectMocks
    private MediaService mediaService;

    @Test
    @DisplayName("uploadAndSaveMedia should upload files to Cloudinary, save media entities, and return MediaOutput list")
    void uploadAndSaveMedia_withValidFiles_shouldUploadAndSaveMedia() throws IOException {
        // Arrange
        String userId = "user-123";
        byte[] content1 = "image-bytes-1".getBytes();
        byte[] content2 = "image-bytes-2".getBytes();

        MultipartFile file1 = new MockMultipartFile("files", "photo1.jpg", "image/jpeg", content1);
        MultipartFile file2 = new MockMultipartFile("files", "photo2.png", "image/png", content2);
        List<MultipartFile> files = List.of(file1, file2);

        String url1 = "https://res.cloudinary.com/demo/image/upload/photo1.jpg";
        String url2 = "https://res.cloudinary.com/demo/image/upload/photo2.png";

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(content1, ObjectUtils.emptyMap())).thenReturn(Map.of("secure_url", url1));
        when(uploader.upload(content2, ObjectUtils.emptyMap())).thenReturn(Map.of("secure_url", url2));

        Media savedMedia1 = Media.builder()
                .id("media-1")
                .url(url1)
                .status(MediaStatus.PENDING)
                .userId(userId)
                .build();

        Media savedMedia2 = Media.builder()
                .id("media-2")
                .url(url2)
                .status(MediaStatus.PENDING)
                .userId(userId)
                .build();

        when(mediaRepository.saveAll(anyList())).thenReturn(List.of(savedMedia1, savedMedia2));

        // Act
        List<MediaOutput> result = mediaService.uploadAndSaveMedia(files, userId);

        // Assert
        assertThat(result)
                .isNotNull()
                .hasSize(2);

        assertThat(result.get(0).id()).isEqualTo("media-1");
        assertThat(result.get(0).url()).isEqualTo(url1);
        assertThat(result.get(1).id()).isEqualTo("media-2");
        assertThat(result.get(1).url()).isEqualTo(url2);

        verify(uploader).upload(content1, ObjectUtils.emptyMap());
        verify(uploader).upload(content2, ObjectUtils.emptyMap());
        verify(mediaRepository).saveAll(argThat(savedList -> {
            List<Media> entities = (List<Media>) savedList;
            return entities.size() == 2
                    && entities.get(0).getUrl().equals(url1)
                    && entities.get(0).getStatus() == MediaStatus.PENDING
                    && entities.get(0).getUserId().equals(userId)
                    && entities.get(1).getUrl().equals(url2)
                    && entities.get(1).getStatus() == MediaStatus.PENDING
                    && entities.get(1).getUserId().equals(userId);
        }));
    }

    @Test
    @DisplayName("uploadAndSaveMedia should return empty list when empty files list is provided")
    void uploadAndSaveMedia_withEmptyFilesList_shouldSaveEmptyListAndReturnEmptyOutput() {
        // Arrange
        String userId = "user-123";
        List<MultipartFile> files = Collections.emptyList();

        when(mediaRepository.saveAll(Collections.emptyList())).thenReturn(Collections.emptyList());

        // Act
        List<MediaOutput> result = mediaService.uploadAndSaveMedia(files, userId);

        // Assert
        assertThat(result).isEmpty();
        verify(mediaRepository).saveAll(Collections.emptyList());
        verifyNoInteractions(cloudinary);
    }

    @Test
    @DisplayName("uploadAndSaveMedia should throw RuntimeException when Cloudinary upload throws IOException")
    void uploadAndSaveMedia_whenCloudinaryUploadThrowsIOException_shouldThrowRuntimeException() throws IOException {
        // Arrange
        String userId = "user-123";
        byte[] content = "image-bytes".getBytes();
        MultipartFile file = new MockMultipartFile("file", "broken.jpg", "image/jpeg", content);

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(content, ObjectUtils.emptyMap()))
                .thenThrow(new IOException("Cloudinary connection failed"));

        // Act & Assert
        assertThatThrownBy(() -> mediaService.uploadAndSaveMedia(List.of(file), userId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Failed to upload media file: broken.jpg");

        verify(uploader).upload(content, ObjectUtils.emptyMap());
        verifyNoInteractions(mediaRepository);
    }

    @Test
    @DisplayName("uploadAndSaveMedia should throw RuntimeException when file.getBytes() throws IOException")
    void uploadAndSaveMedia_whenFileGetBytesThrowsIOException_shouldThrowRuntimeException() throws IOException {
        // Arrange
        String userId = "user-123";
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("unreadable.jpg");
        when(cloudinary.uploader()).thenReturn(uploader);
        when(file.getBytes()).thenThrow(new IOException("Disk read error"));

        // Act & Assert
        assertThatThrownBy(() -> mediaService.uploadAndSaveMedia(List.of(file), userId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Failed to upload media file: unreadable.jpg");

        verify(cloudinary).uploader();
        verifyNoInteractions(uploader);
        verifyNoInteractions(mediaRepository);
    }

    @Test
    @DisplayName("verifyAndGetMedia should return empty list when mediaIds is null")
    void verifyAndGetMedia_whenMediaIdsIsNull_shouldReturnEmptyList() {
        // Arrange
        String userId = "user-123";

        // Act
        List<String> result = mediaService.verifyAndGetMedia(null, userId);

        // Assert
        assertThat(result).isEmpty();
        verifyNoInteractions(mediaRepository);
    }

    @Test
    @DisplayName("verifyAndGetMedia should return empty list when mediaIds is empty")
    void verifyAndGetMedia_whenMediaIdsIsEmpty_shouldReturnEmptyList() {
        // Arrange
        String userId = "user-123";

        // Act
        List<String> result = mediaService.verifyAndGetMedia(Collections.emptyList(), userId);

        // Assert
        assertThat(result).isEmpty();
        verifyNoInteractions(mediaRepository);
    }

    @Test
    @DisplayName("verifyAndGetMedia should return media URLs when all media are owned by user")
    void verifyAndGetMedia_whenAllMediaOwnedByUser_shouldReturnMediaUrls() {
        // Arrange
        String userId = "user-123";
        List<String> mediaIds = List.of("media-1", "media-2");

        Media media1 = Media.builder()
                .id("media-1")
                .url("https://res.cloudinary.com/demo/image/upload/media1.jpg")
                .userId(userId)
                .build();

        Media media2 = Media.builder()
                .id("media-2")
                .url("https://res.cloudinary.com/demo/image/upload/media2.jpg")
                .userId(userId)
                .build();

        when(mediaRepository.findByIdInAndUserId(List.of("media-1", "media-2"), userId))
                .thenReturn(List.of(media1, media2));

        // Act
        List<String> result = mediaService.verifyAndGetMedia(mediaIds, userId);

        // Assert
        assertThat(result)
                .hasSize(2)
                .containsExactly(
                        "https://res.cloudinary.com/demo/image/upload/media1.jpg",
                        "https://res.cloudinary.com/demo/image/upload/media2.jpg");

        verify(mediaRepository).findByIdInAndUserId(List.of("media-1", "media-2"), userId);
    }

    @Test
    @DisplayName("verifyAndGetMedia should deduplicate media IDs and return media URLs")
    void verifyAndGetMedia_withDuplicateMediaIds_shouldDeduplicateAndReturnMediaUrls() {
        // Arrange
        String userId = "user-123";
        List<String> mediaIdsWithDuplicates = List.of("media-1", "media-2", "media-1");

        Media media1 = Media.builder()
                .id("media-1")
                .url("https://res.cloudinary.com/demo/image/upload/media1.jpg")
                .userId(userId)
                .build();

        Media media2 = Media.builder()
                .id("media-2")
                .url("https://res.cloudinary.com/demo/image/upload/media2.jpg")
                .userId(userId)
                .build();

        when(mediaRepository.findByIdInAndUserId(List.of("media-1", "media-2"), userId))
                .thenReturn(List.of(media1, media2));

        // Act
        List<String> result = mediaService.verifyAndGetMedia(mediaIdsWithDuplicates, userId);

        // Assert
        assertThat(result)
                .hasSize(2)
                .containsExactly(
                        "https://res.cloudinary.com/demo/image/upload/media1.jpg",
                        "https://res.cloudinary.com/demo/image/upload/media2.jpg");

        verify(mediaRepository).findByIdInAndUserId(List.of("media-1", "media-2"), userId);
    }

    @Test
    @DisplayName("verifyAndGetMedia should throw ResponseStatusException BAD_REQUEST when some media are missing or not owned by user")
    void verifyAndGetMedia_whenSomeMediaNotOwnedOrNotFound_shouldThrowBadRequestException() {
        // Arrange
        String userId = "user-123";
        List<String> mediaIds = List.of("media-1", "media-2");

        Media media1 = Media.builder()
                .id("media-1")
                .url("https://res.cloudinary.com/demo/image/upload/media1.jpg")
                .userId(userId)
                .build();

        // Repository returns only media1 (media-2 is not found or owned by another user)
        when(mediaRepository.findByIdInAndUserId(List.of("media-1", "media-2"), userId))
                .thenReturn(List.of(media1));

        // Act & Assert
        assertThatThrownBy(() -> mediaService.verifyAndGetMedia(mediaIds, userId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException rse = (ResponseStatusException) exception;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo("One or more media items are invalid or not owned by this user.");
                });

        verify(mediaRepository).findByIdInAndUserId(List.of("media-1", "media-2"), userId);
    }

    @Test
    @DisplayName("verifyAndGetMedia should throw ResponseStatusException BAD_REQUEST when no media are found for user")
    void verifyAndGetMedia_whenNoMediaFoundForUser_shouldThrowBadRequestException() {
        // Arrange
        String userId = "user-123";
        List<String> mediaIds = List.of("media-1");

        when(mediaRepository.findByIdInAndUserId(List.of("media-1"), userId))
                .thenReturn(Collections.emptyList());

        // Act & Assert
        assertThatThrownBy(() -> mediaService.verifyAndGetMedia(mediaIds, userId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException rse = (ResponseStatusException) exception;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo("One or more media items are invalid or not owned by this user.");
                });

        verify(mediaRepository).findByIdInAndUserId(List.of("media-1"), userId);
    }
}
