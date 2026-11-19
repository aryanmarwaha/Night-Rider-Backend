package in.theriders.identity.core.model;

/**
 * Trusted identity extracted from a Google ID token whose signature and claims were validated.
 * Nullable: email, givenName, familyName, name.
 */
public record GoogleIdentity(
        String subject, String email, boolean emailVerified, String givenName, String familyName, String name) {
}
