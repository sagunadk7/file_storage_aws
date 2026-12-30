package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record FilePatchRequestDto(
        String name,
        UUID movedToFolderId
) {
}
