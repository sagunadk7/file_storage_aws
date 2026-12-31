package com.sagun.file_storage_aws.dto.request;

import java.util.UUID;

public record FilePatchRequestDto(
        String name,
        UUID movedToFolderId
) {
}
