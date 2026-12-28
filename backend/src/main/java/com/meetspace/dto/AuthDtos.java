package com.meetspace.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.meetspace.model.AppUser;
import com.meetspace.model.UserRole;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String displayName,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 12, max = 72)
            @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password
    ) {
        public RegisterRequest {
            if (displayName != null) displayName = displayName.trim();
            if (email != null) email = email.trim();
        }

        @Override public String toString() { return "RegisterRequest[redacted]"; }
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(max = 72)
            @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password
    ) {
        public LoginRequest {
            if (email != null) email = email.trim();
        }

        @Override public String toString() { return "LoginRequest[redacted]"; }
    }

    public record UserView(Long id, String displayName, String email, UserRole role) {
        public static UserView from(AppUser user) {
            return new UserView(user.getId(), user.getDisplayName(), user.getEmail(), user.getRole());
        }
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserView user) {
        @Override public String toString() { return "TokenResponse[redacted]"; }
    }
}
