package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UpdateProfileResponseDTO (
        UUID userId,
        String username,
        String email,
        Instant updatedAt,
        List<String> messages
){
    public static UpdateProfileResponseDTO from(User user, List<String> messages){
        return new UpdateProfileResponseDTO(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.getUpdatedAt(),
                messages
        );
    }
}
