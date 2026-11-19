package in.theriders.identity.core.web.dto;

public record OtpRequestResponse(String message, long expiresInSeconds, long resendAvailableInSeconds) {
}
