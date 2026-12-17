package com.ownly.backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Size(min = 3, max = 32)
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username may contain only letters, digits, dots, underscores, or hyphens")
            String username,
            @NotBlank @Email String email,
            @Size(max = 20) String phoneNumber,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String confirmPassword,
            @AssertTrue(message = "You must accept the Privacy Policy and Terms of Service") boolean acceptedTerms,
            boolean rememberMe,
            String deviceLabel
    ) {}

    public record LoginRequest(
            @NotBlank String identifier,
            @NotBlank String password,
            boolean rememberMe,
            String deviceLabel
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken
    ) {}

    public record LogoutRequest(
            String refreshToken
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank String resetCode,
            @NotBlank @Size(min = 8, max = 100) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record ReauthRequest(
            @NotBlank String password
    ) {}

    public record ReauthResponse(
            String reauthToken,
            long expiresInSeconds
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @Size(max = 20) String phoneNumber,
            @Size(max = 10) String currency,
            @Size(max = 20) String preferredTheme,
            Integer notificationLeadDays,
            Boolean biometricLockEnabled,
            @Size(max = 200) String addressSummary,
            @Size(max = 100) String emergencyContactName
    ) {}

    public record UserProfileResponse(
            String id,
            String fullName,
            String username,
            String email,
            String phoneNumber,
            String currency,
            String preferredTheme,
            int notificationLeadDays,
            boolean biometricLockEnabled,
            String addressSummary,
            String emergencyContactName,
            Instant createdAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            long accessTokenExpiresInSeconds,
            UserProfileResponse user
    ) {}

    public record MessageResponse(
            String message,
            String devResetCode
    ) {}
}
