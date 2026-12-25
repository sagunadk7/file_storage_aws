package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.Folder;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record FolderDetailResponseDto(
        UUID folderId,
        String folderName,
        UUID parentFolderId,
        UUID userId,
        boolean isRootFolder,
        List<FileResponseDto> files,
        List<SubFolderDto> subFolders,
        Instant createdAt,
        Instant updatedAt
) {

    public static FolderDetailResponseDto from(Folder folder, List<FileResponseDto> files, List<SubFolderDto> subFolders){
        return FolderDetailResponseDto.builder()
                .folderId(folder.getFolderId())
                .folderName(folder.getName())
                .parentFolderId(folder.getParentFolder() != null
                    ? folder.getParentFolder().getFolderId(): null)
                .userId(folder.getOwner().getUserId())
                .isRootFolder(folder.getParentFolder() == null)
                .files(files)
                .subFolders(subFolders)
                .createdAt(folder.getCreatedAt())
                .updatedAt(folder.getUpdatedAt())
                .build();
    }

    public static FolderDetailResponseDto root(UUID userId, List<SubFolderDto> subFolders){
        return FolderDetailResponseDto.builder()
                .folderId(null)
                .folderName("/")
                .parentFolderId(null)
                .userId(userId)
                .isRootFolder(true)
                .files(List.of())
                .subFolders(subFolders)
                .createdAt(null)
                .updatedAt(null)
                .build();
    }

}
