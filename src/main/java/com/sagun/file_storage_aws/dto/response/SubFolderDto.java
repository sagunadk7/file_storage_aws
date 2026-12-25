package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.Folder;
import lombok.Builder;

import java.util.UUID;

@Builder
public record SubFolderDto(
    UUID folderId,
    String folderName
)
{
    public static SubFolderDto from (Folder folder){
        return SubFolderDto.builder()
                .folderId(folder.getFolderId())
                .folderName(folder.getName())
                .build();
    }
}
