package in.theriders.user.api.model;

import java.util.UUID;

/**
 * Public, read-only view of a user account exposed to other modules.
 * Never exposes the user service's JPA entity. Nullable: email, phoneNumber, displayName, firstName, lastName.
 */
public record UserAccount(
        UUID id,
        String email,
        String phoneNumber,
        String displayName,
        String firstName,
        String lastName,
        boolean emailVerified,
        boolean phoneVerified,
        UserStatus status) {

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    /** True once the minimum profile fields the app needs have been filled in. */
    public boolean profileComplete() {
        return firstName != null && !firstName.isBlank() && displayName != null && !displayName.isBlank();
    }
}
