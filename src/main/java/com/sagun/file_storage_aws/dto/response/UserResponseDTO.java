package com.sagun.file_storage_aws.dto.response;

import com.sagun.file_storage_aws.entity.User;

import java.time.Instant;
import java.util.UUID;

public  record UserResponseDTO(
        UUID id,
        String username,
        String email,
        String accessToken,
        String tokenType,
        Instant expiresAt
) {
    public static UserResponseDTO from (User user, String accessToken,String tokenType, Instant expiresAt){

        return new UserResponseDTO(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                accessToken,
                tokenType,
                expiresAt
        );
    }


}
