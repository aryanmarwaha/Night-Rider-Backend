package in.theriders.identity.core.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        @JsonProperty("isNewUser") boolean isNewUser,
        AuthenticatedUser user) {
}
