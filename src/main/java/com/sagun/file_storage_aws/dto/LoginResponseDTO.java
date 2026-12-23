
package com.sagun.file_storage_aws.dto;

import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.principal.UserPrincipal;

import java.time.Instant;
import java.util.UUID;

public record LoginResponseDTO(

        UUID id,

        String username,

        String email,

        String accessToken,

        String tokenType,

        Instant expiresAt

) {
    public static LoginResponseDTO from(
            UserPrincipal user,
            String accessToken,
            Instant expiresAt
    ) {
        return new LoginResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                accessToken,
                "Bearer",
                expiresAt
        );
    }
}
