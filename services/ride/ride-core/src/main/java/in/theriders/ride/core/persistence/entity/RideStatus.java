package in.theriders.ride.core.persistence.entity;

/** Lifecycle: SCHEDULED → ONGOING → COMPLETED, or SCHEDULED → CANCELLED. */
public enum RideStatus {
    SCHEDULED,
    ONGOING,
    COMPLETED,
    CANCELLED
}
