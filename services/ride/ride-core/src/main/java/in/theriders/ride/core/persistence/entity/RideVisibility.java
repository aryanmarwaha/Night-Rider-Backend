package in.theriders.ride.core.persistence.entity;

/** PUBLIC rides appear in discovery; PRIVATE rides are reachable only by id (shared link) or via a linked chat. */
public enum RideVisibility {
    PUBLIC,
    PRIVATE
}
