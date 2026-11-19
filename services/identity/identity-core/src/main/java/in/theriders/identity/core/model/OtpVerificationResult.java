package in.theriders.identity.core.model;

public enum OtpVerificationResult {
    VERIFIED,
    INVALID,
    EXPIRED,
    ATTEMPTS_EXCEEDED,
    NOT_FOUND
}
