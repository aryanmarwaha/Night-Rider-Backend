package in.theriders.ride.core.persistence.entity;

/** PENDING (awaiting approval), JOINED, REJECTED, LEFT (by themselves) or REMOVED (by the organizer; can't re-join). */
public enum ParticipantStatus {
    PENDING,
    JOINED,
    REJECTED,
    LEFT,
    REMOVED
}
