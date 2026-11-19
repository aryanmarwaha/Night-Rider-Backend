package in.theriders.chat.core.model;

import in.theriders.chat.core.persistence.entity.ConversationStatus;
import in.theriders.chat.core.persistence.entity.ConversationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The shared (viewer-independent) part of a conversation, pushed when it changes. Clients keep their own unread/role. */
public record ConversationChangePayload(
        UUID id,
        ConversationType type,
        String title,
        String description,
        String displayPictureUrl,
        ConversationStatus status,
        long memberCount,
        List<UUID> pinnedMessageIds,
        Instant lastActivityAt) {
}
