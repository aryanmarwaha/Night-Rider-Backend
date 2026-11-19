package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.WaypointKind;

/** {@code name} and {@code placeId} are optional. */
public record WaypointInput(WaypointKind kind, double lat, double lng, String name, String placeId) {
}
