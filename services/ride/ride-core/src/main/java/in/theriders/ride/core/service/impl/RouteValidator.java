package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.config.RidesProperties;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.model.RouteInput;
import in.theriders.ride.core.model.WaypointInput;
import in.theriders.ride.core.persistence.entity.RideRoute;
import in.theriders.ride.core.persistence.entity.WaypointKind;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Checks a route from the app: START first, END last, STOPs between; coordinates in range; the polyline decodes
 * and begins/ends near START/END (it is snapped to roads, so a tolerance applies).
 */
@Component
class RouteValidator {

    private final RidesProperties properties;

    RouteValidator(RidesProperties properties) {
        this.properties = properties;
    }

    RideRoute validate(RouteInput route) {
        if (route == null) throw new RideErrors.InvalidRouteException("A route is required.");
        List<WaypointInput> waypoints = route.waypoints();
        if (waypoints == null || waypoints.size() < 2 || waypoints.size() > properties.maxWaypoints()) {
            throw new RideErrors.InvalidRouteException(
                    "A route needs between 2 and " + properties.maxWaypoints() + " waypoints.");
        }
        for (int i = 0; i < waypoints.size(); i++) {
            WaypointInput waypoint = waypoints.get(i);
            if (waypoint == null || waypoint.kind() == null) throw new RideErrors.InvalidRouteException("Every waypoint needs a kind.");
            WaypointKind expected = i == 0 ? WaypointKind.START : i == waypoints.size() - 1 ? WaypointKind.END : WaypointKind.STOP;
            if (waypoint.kind() != expected) {
                throw new RideErrors.InvalidRouteException("Waypoints must be START, then STOPs, then END.");
            }
            if (!Geo.validLatLng(waypoint.lat(), waypoint.lng())) {
                throw new RideErrors.InvalidRouteException("Waypoint coordinates are out of range.");
            }
        }
        if (route.distanceMeters() != null && route.distanceMeters() < 0
                || route.durationSeconds() != null && route.durationSeconds() < 0) {
            throw new RideErrors.InvalidRouteException("Distance and duration can't be negative.");
        }

        List<double[]> points;
        try {
            points = PolylineCodec.decode(route.encodedPolyline() == null ? "" : route.encodedPolyline());
        } catch (IllegalArgumentException ex) {
            throw new RideErrors.InvalidRouteException("The route polyline is not a valid encoded polyline.");
        }
        if (points.size() < 2) throw new RideErrors.InvalidRouteException("The route polyline needs at least 2 points.");

        WaypointInput start = waypoints.getFirst();
        WaypointInput end = waypoints.getLast();
        double[] first = points.getFirst();
        double[] last = points.getLast();
        int tolerance = properties.routeEndpointToleranceMeters();
        if (Geo.distanceMeters(first[0], first[1], start.lat(), start.lng()) > tolerance
                || Geo.distanceMeters(last[0], last[1], end.lat(), end.lng()) > tolerance) {
            throw new RideErrors.InvalidRouteException("The polyline doesn't start at START or end at END.");
        }
        return new RideRoute(route.encodedPolyline(), route.distanceMeters(), route.durationSeconds(),
                start.lat(), start.lng(), end.lat(), end.lng());
    }
}
