package in.theriders.identity.core.model;

import java.time.Instant;

/** Verified contents of a Step 1 token. {@code flowId} (the {@code jti}) binds OTP challenges to this sign-in flow. */
public record Step1Context(String flowId, NormalizedIdentifier identifier, Instant expiresAt) {
}
