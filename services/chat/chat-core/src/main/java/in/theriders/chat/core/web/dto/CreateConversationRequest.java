package in.theriders.chat.core.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record CreateConversationRequest(
        @NotBlank @Size(max = 80) String title,
        @Size(max = 500) String description,
        @Size(max = 100) Set<@NotNull UUID> memberIds) {
}
