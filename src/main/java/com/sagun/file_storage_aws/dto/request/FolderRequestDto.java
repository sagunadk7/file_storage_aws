package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record FolderRequestDto(

        @NotBlank(message = "Folder name is required")
        @Size(min = 1, max=255,message = "Folder name  must be between 1 and 255")
        @Pattern(regexp = "^[^\\\\/:*?\"<>|]+$", message = "Folder name contains invalid characters")
        String folderName,

        UUID parentFolderId
) {
}
