package in.theriders.identity.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code currentPassword} is required only when the account already has a password. */
public record SetPasswordRequest(
        @Size(max = 128) String currentPassword,
        @NotBlank @Size(max = 128) String newPassword) {
}
