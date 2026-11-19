package in.theriders.identity.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IdentifyRequest(
        @NotBlank String identifierType,
        @NotBlank @Size(max = 320) String identifier) {
}
