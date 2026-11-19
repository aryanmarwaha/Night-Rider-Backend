package in.theriders.ride.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** The exact type and size of the image the client is about to upload. */
public record RideUploadUrlRequest(@NotBlank @Size(max = 100) String contentType, @NotNull @Positive Long sizeBytes) {
}
