package in.theriders.user.core.model;

/**
 * Only these fields can be changed by the account owner. Null means "leave unchanged"; for the optional text fields
 * (middle/last name, username, bio, home city) an empty string clears the value. Avatar/cover keys must come from the
 * matching upload-url endpoint; removing a photo has its own DELETE endpoint.
 */
public record UpdateProfileCommand(
        String displayName,
        String firstName,
        String middleName,
        String lastName,
        String username,
        String bio,
        String homeCity,
        String avatarKey,
        String coverKey) {
}
