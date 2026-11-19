package in.theriders.chat.core.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** {@code images} for PLAIN_TEXT_WITH_IMAGES, {@code rideRefId} for RIDE. */
public record MessageMetadataRequest(@Size(max = 10) List<@NotNull @Valid MessageImageRequest> images, UUID rideRefId) {
}
