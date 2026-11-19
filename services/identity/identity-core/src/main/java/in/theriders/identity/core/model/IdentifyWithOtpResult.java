package in.theriders.identity.core.model;

/** Result of identify + auto-send. {@code otp} is null when no code was sent (password account or delivery failure). */
public record IdentifyWithOtpResult(IdentifyResult identify, IssuedOtp otp) {
}
