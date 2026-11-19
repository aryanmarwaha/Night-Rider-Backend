package in.theriders.chat.core.model;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.core.persistence.entity.ConversationStatus;
import in.theriders.chat.core.persistence.entity.ConversationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A conversation as seen by one member.
 *
 * @param displayPictureUrl short-lived presigned URL of the logo (null if none)
 * @param lastMessage       null if no message was sent yet
 */
public record ConversationView(
        UUID id,
        ConversationType type,
        String title,
        String description,
        String displayPictureKey,
        String displayPictureUrl,
        ConversationStatus status,
        UUID createdBy,
        long memberCount,
        ConversationRole myRole,
        long unreadCount,
        List<UUID> pinnedMessageIds,
        MessageView lastMessage,
        Instant lastActivityAt,
        Instant createdAt,
        Instant updatedAt) {
}
