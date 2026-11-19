package in.theriders.chat.api.service;

import in.theriders.chat.api.model.ConversationRole;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Public membership API for other modules. Runs in the caller's transaction. No permission checks: the caller has
 * already decided the change is allowed (e.g. a rider joined a ride linked to this conversation).
 */
public interface ConversationMembershipService {

    /**
     * Adds (or re-activates) the users as MEMBERs. Users already active keep their role. If the conversation's member
     * limit is reached, the remaining users are skipped.
     *
     * @return the users that were not active members before this call and now are
     */
    Set<UUID> addMembers(UUID conversationId, Collection<UUID> userIds);

    /**
     * Removes an active MEMBER. OWNERs and ADMINs are never removed this way.
     *
     * @return true if the user was removed
     */
    boolean removeMember(UUID conversationId, UUID userId);

    /** The user's role if they are an active member. */
    Optional<ConversationRole> activeRole(UUID conversationId, UUID userId);

    /** Ids of every active member (empty if the conversation doesn't exist). */
    Set<UUID> activeMemberIds(UUID conversationId);
}
