package in.theriders.identity.core.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Response of {@code /identify/send-otp}. {@code otpSent} is true when a login code was sent;
 * {@code expiresInSeconds} and {@code resendAvailableInSeconds} are null when no code was sent.
 */
public record IdentifyWithOtpResponse(
        @JsonProperty("isPasswordSet") boolean isPasswordSet,
        String step1Token,
        Instant validTill,
        boolean otpSent,
        Long expiresInSeconds,
        Long resendAvailableInSeconds) {
}
