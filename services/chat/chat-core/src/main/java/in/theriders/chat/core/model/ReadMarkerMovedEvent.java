package in.theriders.chat.core.model;

import java.util.UUID;

public record ReadMarkerMovedEvent(UUID conversationId, UUID userId, UUID lastReadMessageId) {
}
