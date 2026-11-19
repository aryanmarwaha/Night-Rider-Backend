package in.theriders.user.core.web.dto;

import in.theriders.user.core.persistence.entity.UserEntity;
import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String email,
        String phoneNumber,
        boolean emailVerified,
        boolean phoneVerified,
        String displayName,
        String firstName,
        String middleName,
        String lastName,
        boolean profileComplete,
        Instant memberSince) {

    public static UserProfileResponse from(UserEntity user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getEmailVerifiedAt() != null,
                user.getPhoneVerifiedAt() != null,
                user.getDisplayName(),
                user.getFirstName(),
                user.getMiddleName(),
                user.getLastName(),
                notBlank(user.getFirstName()) && notBlank(user.getDisplayName()),
                user.getCreatedAt());
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
