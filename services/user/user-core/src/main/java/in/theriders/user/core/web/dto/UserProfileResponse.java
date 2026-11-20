package in.theriders.user.core.web.dto;

import in.theriders.media.api.service.MediaStorageService;
import in.theriders.user.core.persistence.entity.UserEntity;
import java.time.Instant;
import java.util.UUID;

/** The signed-in rider's own profile. Photo URLs are short-lived; cache images by the key. */
public record UserProfileResponse(
        UUID id,
        String email,
        String phoneNumber,
        boolean emailVerified,
        boolean phoneVerified,
        boolean verified,
        String displayName,
        String firstName,
        String middleName,
        String lastName,
        String username,
        String bio,
        String homeCity,
        String avatarKey,
        String avatarUrl,
        String coverKey,
        String coverUrl,
        boolean profileComplete,
        Instant memberSince) {

    public static UserProfileResponse from(UserEntity user, MediaStorageService media) {
        boolean emailVerified = user.getEmailVerifiedAt() != null;
        boolean phoneVerified = user.getPhoneVerifiedAt() != null;
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                emailVerified,
                phoneVerified,
                emailVerified || phoneVerified,
                user.getDisplayName(),
                user.getFirstName(),
                user.getMiddleName(),
                user.getLastName(),
                user.getUsername(),
                user.getBio(),
                user.getHomeCity(),
                user.getAvatarKey(),
                media.readUrl(user.getAvatarKey()),
                user.getCoverKey(),
                media.readUrl(user.getCoverKey()),
                notBlank(user.getFirstName()) && notBlank(user.getDisplayName()),
                user.getCreatedAt());
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
