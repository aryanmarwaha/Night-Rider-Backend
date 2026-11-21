package in.theriders.ride.core.model;

/** UPCOMING: SCHEDULED/ONGOING, soonest first. PAST: COMPLETED/CANCELLED, latest first. */
public enum MyRidesWhen {
    /** Not finished yet: SCHEDULED and ONGOING. */
    UPCOMING,
    /** COMPLETED and CANCELLED, newest first. */
    PAST,
    /** Started and not finished: ONGOING. */
    ACTIVE,
    /** Not started yet: SCHEDULED. */
    NOT_STARTED
}
