package in.theriders.ride.core.persistence.entity;

/** Position of a waypoint in the route: exactly one START (first) and one END (last), STOPs in between. */
public enum WaypointKind {
    START,
    STOP,
    END
}
