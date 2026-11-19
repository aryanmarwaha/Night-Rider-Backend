package in.theriders.user.api.model;

import java.time.Instant;
import java.util.UUID;

/** The fields of a user that other riders may see (same as {@code GET /api/v1/users/{id}}). */
public record UserPublicProfile(UUID id, String displayName, Instant memberSince) {
}
