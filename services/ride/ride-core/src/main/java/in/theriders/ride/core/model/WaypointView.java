package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.WaypointKind;

public record WaypointView(int position, WaypointKind kind, double lat, double lng, String name, String placeId) {
}
