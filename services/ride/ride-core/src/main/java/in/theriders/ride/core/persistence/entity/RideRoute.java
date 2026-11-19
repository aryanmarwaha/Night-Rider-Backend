package in.theriders.ride.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * The route drawn by the app (Google Maps/Routes): the encoded polyline plus summary numbers. Start and end
 * coordinates are copied out of the waypoints so "rides near me" can use an index.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RideRoute {

    /** Google encoded polyline (precision 5). */
    @Column(name = "route_polyline", columnDefinition = "text", nullable = false)
    private String encodedPolyline;

    @Column(name = "route_distance_meters")
    private Integer distanceMeters;

    @Column(name = "route_duration_seconds")
    private Integer durationSeconds;

    @Column(name = "start_lat", nullable = false)
    private double startLat;

    @Column(name = "start_lng", nullable = false)
    private double startLng;

    @Column(name = "end_lat", nullable = false)
    private double endLat;

    @Column(name = "end_lng", nullable = false)
    private double endLng;

    public RideRoute(String encodedPolyline, Integer distanceMeters, Integer durationSeconds,
                     double startLat, double startLng, double endLat, double endLng) {
        this.encodedPolyline = encodedPolyline;
        this.distanceMeters = distanceMeters;
        this.durationSeconds = durationSeconds;
        this.startLat = startLat;
        this.startLng = startLng;
        this.endLat = endLat;
        this.endLng = endLng;
    }
}
