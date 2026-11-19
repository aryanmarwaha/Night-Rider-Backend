package in.theriders.ride.core.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Ride limits, bound from {@code theriders.rides.*}.
 *
 * @param maxImages                     images per ride
 * @param maxWaypoints                  waypoints per route (Google Directions allows 25)
 * @param startWindow                   how long before {@code startsAt} the organizer may start the ride
 * @param routeEndpointToleranceMeters  max distance between the polyline's ends and the START/END waypoints
 * @param defaultSearchRadiusKm         radius for {@code near} searches without {@code radiusKm}
 * @param maxSearchRadiusKm             largest allowed {@code radiusKm}
 * @param defaultPageSize               page size without {@code limit}
 * @param maxPageSize                   largest allowed {@code limit}
 */
@ConfigurationProperties(prefix = "theriders.rides")
public record RidesProperties(
        @DefaultValue("10") int maxImages,
        @DefaultValue("25") int maxWaypoints,
        @DefaultValue("60m") Duration startWindow,
        @DefaultValue("500") int routeEndpointToleranceMeters,
        @DefaultValue("25") double defaultSearchRadiusKm,
        @DefaultValue("200") double maxSearchRadiusKm,
        @DefaultValue("20") int defaultPageSize,
        @DefaultValue("50") int maxPageSize) {
}
