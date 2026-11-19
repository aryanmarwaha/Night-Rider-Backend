package in.theriders.chat.core.model;

import java.util.UUID;

/** Title, description, logo, pins or status changed. */
public record ConversationChangedEvent(UUID conversationId) {
}
