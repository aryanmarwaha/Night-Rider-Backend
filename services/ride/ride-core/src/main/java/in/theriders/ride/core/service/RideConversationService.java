package in.theriders.ride.core.service;

import in.theriders.ride.core.model.ConversationLinkCommand;
import in.theriders.ride.core.model.RideView;
import java.util.UUID;

/** Linking a ride to a chat (organizer only; SCHEDULED or ONGOING rides). */
public interface RideConversationService {

    /** Creates or attaches a conversation (replacing any current link) and posts a RIDE_LINKED system message. */
    RideView link(UUID userId, UUID rideId, ConversationLinkCommand command);

    /** Unlinks the conversation. The chat and its members stay, except riders the ride had added. */
    RideView unlink(UUID userId, UUID rideId);
}
