package in.theriders.chat.core.service;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.core.model.MemberView;
import in.theriders.platform.common.CursorPage;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Member endpoints. {@code userId} is always the caller. */
public interface MemberManagementService {

    CursorPage<MemberView> list(UUID userId, UUID conversationId, String cursor, Integer limit);

    /** Owner/admin only. Returns the members that were added. */
    List<MemberView> add(UUID userId, UUID conversationId, Set<UUID> newMemberIds);

    /** Owner only. Setting OWNER transfers ownership (the caller becomes ADMIN). */
    MemberView changeRole(UUID userId, UUID conversationId, UUID memberId, ConversationRole role);

    /** Owner removes admins/members, admins remove members. */
    void remove(UUID userId, UUID conversationId, UUID memberId);

    /** Ownership passes to the oldest admin (else oldest member); the last member leaving archives the conversation. */
    void leave(UUID userId, UUID conversationId);

    /**
     * Mutes the caller's pushes for this chat until {@code mutedUntil} (null unmutes; a far-future instant means
     * "until I turn it back on"). Returns the stored value.
     */
    Instant mute(UUID userId, UUID conversationId, Instant mutedUntil);

    /** Moves the caller's read marker forward (never backwards). */
    void markRead(UUID userId, UUID conversationId, UUID lastReadMessageId);
}
