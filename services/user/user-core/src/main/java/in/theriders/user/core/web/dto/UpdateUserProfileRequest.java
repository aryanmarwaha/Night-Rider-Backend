package in.theriders.user.core.web.dto;

import jakarta.validation.constraints.Size;

/**
 * Only explicitly editable fields. Identity, verification and status fields are deliberately absent,
 * so they cannot be changed through this endpoint. Omitted/null fields are left unchanged; an empty string clears
 * middleName, lastName, username, bio and homeCity. {@code avatarKey}/{@code coverKey} come from the upload-url
 * endpoints after the client uploaded the file.
 */
public record UpdateUserProfileRequest(
        @Size(max = 50) String displayName,
        @Size(max = 50) String firstName,
        @Size(max = 50) String middleName,
        @Size(max = 50) String lastName,
        @Size(max = 21) String username,
        @Size(max = 160) String bio,
        @Size(max = 60) String homeCity,
        @Size(max = 300) String avatarKey,
        @Size(max = 300) String coverKey) {
}
