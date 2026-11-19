package in.theriders.chat.core.model;

import in.theriders.chat.api.model.ConversationRole;
import java.time.Instant;
import java.util.UUID;

/**
 * An active member with their public display name.
 *
 * @param lastReadMessageId the member's read marker (for "Seen"); null if they haven't read anything yet
 */
public record MemberView(UUID userId, String displayName, ConversationRole role, Instant joinedAt, UUID lastReadMessageId) {
}
