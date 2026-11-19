package in.theriders.chat.core.web.dto;

import in.theriders.chat.api.model.ConversationRole;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull ConversationRole role) {
}
