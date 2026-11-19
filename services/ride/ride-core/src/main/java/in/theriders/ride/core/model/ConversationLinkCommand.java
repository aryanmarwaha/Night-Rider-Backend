package in.theriders.ride.core.model;

import java.util.UUID;

/** {@code conversationId} is required for ATTACH and must be absent for CREATE. */
public record ConversationLinkCommand(ConversationLinkMode mode, UUID conversationId) {
}
