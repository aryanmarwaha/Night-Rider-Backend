package in.theriders.ride.core.config;

import in.theriders.platform.web.PublicEndpoint;
import in.theriders.platform.web.PublicEndpointsContributor;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

/**
 * Guests (no token) may browse rides: discovery and ride detail are public read-only. The detail pattern only
 * matches UUIDs, so {@code /rides/mine} and {@code /rides/bookmarked} stay authenticated.
 */
@Component
public class RidesPublicEndpoints implements PublicEndpointsContributor {

    @Override
    public List<PublicEndpoint> publicEndpoints() {
        return List.of(
                new PublicEndpoint(HttpMethod.GET, "/api/v1/rides"),
                new PublicEndpoint(HttpMethod.GET, "/api/v1/rides/count"),
                new PublicEndpoint(HttpMethod.GET, "/api/v1/rides/{rideId:[0-9a-fA-F\\-]{36}}"));
    }
}
