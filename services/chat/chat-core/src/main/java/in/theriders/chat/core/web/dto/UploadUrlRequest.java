package in.theriders.chat.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * The exact type and size of the file the client is about to upload (both are part of the signature).
 */
public record UploadUrlRequest(
        @NotBlank @Size(max = 100) String contentType,
        @NotNull @Positive Long sizeBytes
) {
}
