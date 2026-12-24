package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.User;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record MeResponseDto(
        UUID userId,
        String username,
        Long storageQuotaBytes,
        Long storageUsedBytes,
        Instant createdAt
) {
    public static MeResponseDto from(User user){
        return MeResponseDto.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .storageQuotaBytes(user.getStorageQuotaBytes())
                .storageUsedBytes(user.getStorageUsedBytes())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
