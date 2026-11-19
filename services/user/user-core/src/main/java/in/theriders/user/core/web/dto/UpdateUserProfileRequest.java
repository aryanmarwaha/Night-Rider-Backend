package in.theriders.user.core.web.dto;

import jakarta.validation.constraints.Size;

/**
 * Only explicitly editable fields. Identity, verification and status fields are deliberately absent,
 * so they cannot be changed through this endpoint. Omitted/null fields are left unchanged.
 */
public record UpdateUserProfileRequest(
        @Size(max = 50) String displayName,
        @Size(max = 50) String firstName,
        @Size(max = 50) String middleName,
        @Size(max = 50) String lastName) {
}
