package in.theriders.identity.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordLoginRequest(
        @NotBlank @Size(max = 4096) String step1Token,
        @NotBlank @Size(max = 128) String password) {
}
