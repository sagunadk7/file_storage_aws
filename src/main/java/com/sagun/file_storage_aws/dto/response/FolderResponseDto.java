package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.Folder;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record FolderResponseDto (

        UUID folderId,
        String folderName,
        UUID parentFolderId,
        UUID userId,
        boolean isRootFolder,
        Instant createdAt,
        Instant updatedAt

){
    public static FolderResponseDto from(Folder folder){
        return FolderResponseDto.builder()
                .folderId(folder.getFolderId())
                .folderName(folder.getName())
                .parentFolderId(folder.getParentFolder() != null ? folder.getParentFolder().getFolderId():null)
                .userId(folder.getOwner().getUserId())
                .createdAt(folder.getCreatedAt())
                .updatedAt(folder.getUpdatedAt())
                .build();
    }
}
