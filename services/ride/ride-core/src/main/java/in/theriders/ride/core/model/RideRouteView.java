package in.theriders.ride.core.model;

import java.util.List;

public record RideRouteView(String encodedPolyline, Integer distanceMeters, Integer durationSeconds, List<WaypointView> waypoints) {
}
