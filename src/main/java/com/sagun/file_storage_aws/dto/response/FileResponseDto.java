package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.enums.UploadStatus;
import lombok.Builder;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Builder
public record FileResponseDto(
        UUID fileId,
        String fileName,
        UUID folderId,
        UUID ownerId,
        String mimeType,
        Long sizeBytes,
        UploadStatus status,
        String downloadUrl,
        Instant downloadUrlExpiresAt,
        boolean isTrashed,
        Instant createdAt,
        Instant updatedAt
) {

    public static FileResponseDto from(File file, String downloadUrl, Instant downloadUrlExpiresAt){
        return FileResponseDto.builder()
                .fileId(file.getFileId())
                .fileName(file.getName())
                .folderId(file.getFolder() != null ? file.getFolder().getFolderId() : null)
                .ownerId(file.getOwner().getUserId())
                .mimeType(file.getMimeType())
                .sizeBytes(file.getSizeBytes())
                .status(file.getStatus())
                .downloadUrl(downloadUrl)
                .downloadUrlExpiresAt(downloadUrlExpiresAt)
                .isTrashed(file.getIsTrashed())
                .createdAt(file.getCreatedAt())
                .updatedAt(file.getUpdatedAt())
                .build();
    }

}
