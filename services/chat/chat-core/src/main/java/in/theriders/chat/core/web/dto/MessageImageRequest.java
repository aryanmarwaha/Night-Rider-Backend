package in.theriders.chat.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MessageImageRequest(@NotBlank @Size(max = 300) String mediaKey, @Positive Integer width, @Positive Integer height) {
}
