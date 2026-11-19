package in.theriders.chat.core.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EditMessageRequest(@NotNull @Size(max = 4000) String content) {
}
