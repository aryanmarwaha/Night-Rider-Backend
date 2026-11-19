package in.theriders.user.core.web.dto;

import in.theriders.user.core.persistence.entity.UserEntity;
import java.time.Instant;
import java.util.UUID;

/** Fields visible to other riders. */
public record PublicUserProfileResponse(UUID id, String displayName, Instant memberSince) {

    public static PublicUserProfileResponse from(UserEntity user) {
        return new PublicUserProfileResponse(user.getId(), user.getDisplayName(), user.getCreatedAt());
    }
}
