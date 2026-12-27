package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.enums.UploadStatus;
import lombok.Builder;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
public record PresignedUploadResponseDto(
        UUID fileId,
        String fileName,
        String s3Key,
        UploadStatus status,
        String uploadUrl,
        String httpMethod,
        Map<String, List<String>> requiredHeaders,
        Instant uploadUrlExpiresAt
) {

    public static PresignedUploadResponseDto from(File file, PresignedPutObjectRequest presignedRequest){
        return PresignedUploadResponseDto.builder()
                .fileId(file.getFileId())
                .fileName(file.getName())
                .s3Key(file.getS3Key())
                .status(file.getStatus())
                .uploadUrl(presignedRequest.url().toString())
                .httpMethod("PUT")
                .requiredHeaders(presignedRequest.signedHeaders())
                .uploadUrlExpiresAt(presignedRequest.expiration())
                .build();
    }
}
