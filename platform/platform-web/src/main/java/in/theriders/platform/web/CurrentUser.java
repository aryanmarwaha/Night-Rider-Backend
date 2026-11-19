package in.theriders.platform.web;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Reads the caller's user id from a validated access token (the {@code sub} claim holds the user UUID). */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** For public endpoints: empty for guests (no token). */
    public static Optional<UUID> optionalId(Jwt jwt) {
        return jwt == null ? Optional.empty() : Optional.of(id(jwt));
    }

    public static UUID id(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject == null) throw new IllegalStateException("Access token has no subject");
        return UUID.fromString(subject);
    }
}
