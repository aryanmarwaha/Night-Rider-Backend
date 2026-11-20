package in.theriders.user.core.web.dto;

import in.theriders.media.api.service.MediaStorageService;
import in.theriders.user.core.persistence.entity.UserEntity;
import in.theriders.user.core.persistence.entity.VehicleEntity;
import java.time.Instant;
import java.util.UUID;

/** Fields visible to other riders. Never email or phone. {@code primaryVehicle} is null in search results. */
public record PublicUserProfileResponse(
        UUID id,
        String displayName,
        String username,
        String bio,
        String homeCity,
        String avatarKey,
        String avatarUrl,
        String coverUrl,
        boolean verified,
        VehicleResponse primaryVehicle,
        Instant memberSince) {

    public static PublicUserProfileResponse from(UserEntity user, MediaStorageService media, VehicleEntity primaryVehicle) {
        return new PublicUserProfileResponse(
                user.getId(),
                user.getDisplayName(),
                user.getUsername(),
                user.getBio(),
                user.getHomeCity(),
                user.getAvatarKey(),
                media.readUrl(user.getAvatarKey()),
                media.readUrl(user.getCoverKey()),
                user.getEmailVerifiedAt() != null || user.getPhoneVerifiedAt() != null,
                primaryVehicle == null ? null : VehicleResponse.from(primaryVehicle),
                user.getCreatedAt());
    }

    /** Search rows: no cover, no bike. */
    public static PublicUserProfileResponse summary(UserEntity user, MediaStorageService media) {
        return new PublicUserProfileResponse(
                user.getId(), user.getDisplayName(), user.getUsername(), null, user.getHomeCity(),
                user.getAvatarKey(), media.readUrl(user.getAvatarKey()), null,
                user.getEmailVerifiedAt() != null || user.getPhoneVerifiedAt() != null, null, user.getCreatedAt());
    }
}
