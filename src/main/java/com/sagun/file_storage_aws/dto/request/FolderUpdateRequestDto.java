package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record FolderUpdateRequestDto(

        @Size(min = 1, max = 255, message = "Folder name must be between 1 and 255 characters")
        String name,
        UUID parentFolderId,
        Boolean moveToRoot
) {
}
