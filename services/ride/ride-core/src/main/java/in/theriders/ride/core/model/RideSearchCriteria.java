package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;
import java.util.UUID;

/**
 * Discovery filters; all optional. Without {@code conversationId} only PUBLIC rides are returned and {@code status}
 * defaults to SCHEDULED. With {@code conversationId} (caller must be a member) all of that chat's rides are returned.
 */
public record RideSearchCriteria(
        Double nearLat,
        Double nearLng,
        Double radiusKm,
        Instant from,
        Instant to,
        VehicleType vehicleType,
        RideStatus status,
        UUID conversationId,
        String cursor,
        Integer limit) {
}
