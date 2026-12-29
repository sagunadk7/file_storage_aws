package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record FileDownloadUrlRequestDto(
        @NotBlank(message = "Folder id required")
        UUID folderId,

        @NotBlank(message = "File id required")
        UUID fileId
) {
}
