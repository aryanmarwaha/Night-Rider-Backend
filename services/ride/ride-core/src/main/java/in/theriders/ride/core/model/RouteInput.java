package in.theriders.ride.core.model;

import java.util.List;

/** Route as computed by the app (Google encoded polyline, precision 5). distance/duration are optional. */
public record RouteInput(String encodedPolyline, Integer distanceMeters, Integer durationSeconds, List<WaypointInput> waypoints) {
}
