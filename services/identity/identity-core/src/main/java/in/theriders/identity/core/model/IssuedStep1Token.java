package in.theriders.identity.core.model;

import java.time.Instant;

public record IssuedStep1Token(String value, Instant expiresAt) {
}
