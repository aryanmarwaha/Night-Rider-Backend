package in.theriders.chat.core.model;

import java.util.UUID;

public record ReadMarkerPayload(UUID userId, UUID lastReadMessageId) {
}
