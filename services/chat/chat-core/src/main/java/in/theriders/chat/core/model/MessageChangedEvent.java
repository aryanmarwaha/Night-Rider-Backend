package in.theriders.chat.core.model;

import java.util.UUID;

/** Raised inside the writing transaction; delivered to clients after commit. */
public record MessageChangedEvent(UUID conversationId, UUID messageId, MessageChangeKind kind) {
}
