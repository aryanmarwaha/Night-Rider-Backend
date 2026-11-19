package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.persistence.entity.MessageType;
import java.util.UUID;

/** Validation strategy per client-sendable message type. Add a new type by adding an implementation. */
interface MessageTypeHandler {

    MessageType type();

    PreparedMessage prepare(UUID conversationId, UUID senderId, SendMessageCommand command);

    /** Validates new text for an edit; returns the value to store. */
    String normalizeEditedContent(String content);

    static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
