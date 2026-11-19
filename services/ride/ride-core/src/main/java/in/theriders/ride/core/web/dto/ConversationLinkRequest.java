package in.theriders.ride.core.web.dto;

import in.theriders.ride.core.model.ConversationLinkCommand;
import in.theriders.ride.core.model.ConversationLinkMode;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** {@code {"mode":"CREATE"}} or {@code {"mode":"ATTACH","conversationId":"…"}}. */
public record ConversationLinkRequest(@NotNull ConversationLinkMode mode, UUID conversationId) {

    public ConversationLinkCommand toCommand() {
        return new ConversationLinkCommand(mode, conversationId);
    }
}
