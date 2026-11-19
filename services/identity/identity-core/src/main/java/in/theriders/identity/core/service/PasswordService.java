package in.theriders.identity.core.service;

import in.theriders.identity.core.model.AuthErrors;
import java.util.UUID;

/** Owns password credentials (hashes only). An account without a credential is passwordless. */
public interface PasswordService {

    boolean hasPassword(UUID userId);

    boolean verify(UUID userId, String rawPassword);

    /** Spends comparable time to a real check when there is no account/hash, to reduce timing leaks. */
    void simulateVerification(String rawPassword);

    /** @throws AuthErrors.WeakPasswordException if the password violates the policy. */
    void setPassword(UUID userId, String rawPassword);
}
