package in.theriders.pushnotification.core.web.dto;

import in.theriders.pushnotification.core.persistence.entity.DevicePlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterDeviceRequest(
        @NotBlank @Size(max = 512) String token,
        @NotNull DevicePlatform platform,
        @Size(max = 32) String appVersion) {
}
