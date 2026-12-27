package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.*;

import java.util.UUID;


public record  FileRequestDto(

        @NotNull(message = "Folder is required")
        UUID folderId,

        @NotBlank(message = "File name is required")
        @Size(max = 255,message = "File name must be at most 255 character")
        @Pattern(regexp = "^[^/\\\\]+$", message = "File name must not contain path separators")
        String name,

        @NotBlank(message = "MIME type is required")
        @Size(max = 127, message = "MIME type must be at most 127 character")
        String mimeType,

        @NotNull(message = "File size is required")
        @Positive(message = "File size must be positive")
        Long sizeBytes
) {    }
