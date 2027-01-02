package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.File;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record FileResponseDto(
        UUID fileId,
        String fileName,
        Long fileSize,
        Instant uploadDate
) {
    public static FileResponseDto from(File file){
        return FileResponseDto.builder()
                .fileId(file.getFileId())
                .fileName(file.getName())
                .fileSize(file.getSizeBytes())
                .uploadDate(file.getCreatedAt())
                .build();
    }
}
