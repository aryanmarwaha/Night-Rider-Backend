package in.theriders.chat.api.model;

import java.util.UUID;

/**
 * A server-generated message.
 *
 * @param actorId   the user who caused the event (nullable)
 * @param rideRefId the ride the event is about (nullable)
 */
public record SystemMessageCommand(UUID conversationId, SystemEvent event, UUID actorId, UUID rideRefId) {
}
