package in.theriders.chat.core.model;

import java.util.Set;
import java.util.UUID;

/**
 * @param added       users that became active members
 * @param removed     users that stopped being members (left or removed)
 * @param roleChanged members whose role changed
 */
public record MembersChangedEvent(UUID conversationId, Set<UUID> added, Set<UUID> removed, Set<UUID> roleChanged) {

    public MembersChangedEvent {
        added = Set.copyOf(added);
        removed = Set.copyOf(removed);
        roleChanged = Set.copyOf(roleChanged);
    }
}
