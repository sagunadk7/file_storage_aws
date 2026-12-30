package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.File;
import lombok.Builder;

import java.util.UUID;

@Builder
public record FilePatchResponseDto(
        UUID fileId,
        String newFileName,
        UUID newFolderId
) {
    public static FilePatchResponseDto from (File file) {
        return FilePatchResponseDto.builder()
                .fileId(file.getFileId())
                .newFileName(file.getName())
                .newFolderId(file.getFolder().getFolderId())
                .build();
    }
}
