package com.sagun.file_storage_aws.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public record UpdateProfileRequestDTO(
        boolean updateUsername,
        @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, and hyphens")
        String username,

        boolean updateEmail,
        @Email(message = "Please provide a valid email address")
        @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Invalid email domain")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email,


        boolean updatePassword,
        @Size(min = 8, max = 72, message = "New password must be between 8 and 72 characters")
        String newPassword,

        @Size(max = 72, message = "Current password must not exceed 72 characters")
        String currentPassword
) {
    public UpdateProfileRequestDTO {
        if(username != null){
            username = username.trim().toLowerCase(Locale.ROOT);
        }
        if(email != null){
            email = email.toLowerCase(Locale.ROOT).trim();
        }
    }
    @AssertTrue(message = "At least one update flag must be enabled")
    public boolean isAtLeastOneUpdateRequested() {
        return updateUsername || updateEmail || updatePassword;
    }

    @AssertTrue(message = "Username is required when updateUsername is true")
    public boolean isUsernameProvidedWhenFlagged() {
        return !updateUsername || (username != null && !username.isBlank());
    }

    @AssertTrue(message = "Email is required when updateEmail is true")
    public boolean isEmailProvidedWhenFlagged() {
        return !updateEmail || (email != null && !email.isBlank());
    }

    @AssertTrue(message = "New password is required and must not exceed 72 bytes when updatePassword is true")
    public boolean isNewPasswordValidWhenFlagged() {
        if (!updatePassword) return true;
        return newPassword != null && !newPassword.isBlank()
                && newPassword.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @AssertTrue(message = "Current password is required to change email or password")
    public boolean isCurrentPasswordProvidedForSensitiveChanges() {
        if (!updateEmail && !updatePassword) return true;
        return currentPassword != null && !currentPassword.isBlank();
    }

    @Override
    public String toString() {
        return "UpdateProfileRequestDTO[updateUsername=" + updateUsername + ", username=" + username
                + ", updateEmail=" + updateEmail + ", email=" + email
                + ", updatePassword=" + updatePassword + ", newPassword=****, currentPassword=****]";
    }
}
