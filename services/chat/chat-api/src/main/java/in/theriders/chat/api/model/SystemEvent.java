package in.theriders.chat.api.model;

/** What a SYSTEM message announces. Clients render the text; the server only stores the event and its references. */
public enum SystemEvent {
    /** A ride was created with, or attached to, this conversation. Metadata carries {@code actorId} and {@code rideRefId}. */
    RIDE_LINKED
}
