package in.theriders.ride.core.persistence.entity;

/** OPEN: riders join immediately. APPROVAL_REQUIRED: join requests wait for the organizer. */
public enum JoinPolicy {
    OPEN,
    APPROVAL_REQUIRED
}
