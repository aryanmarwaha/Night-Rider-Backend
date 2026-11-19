package in.theriders.identity.core.model;

import java.time.Duration;

public record IssuedOtp(Duration expiresIn, Duration resendAvailableIn) {
}
