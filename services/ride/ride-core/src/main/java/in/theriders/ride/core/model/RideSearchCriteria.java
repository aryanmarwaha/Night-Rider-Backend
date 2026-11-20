package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;
import java.util.UUID;

/**
 * Discovery filters; all optional. {@code organizerId} narrows to one organizer's rides (for public profiles). Without {@code conversationId} only PUBLIC rides are returned and {@code status}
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
        UUID organizerId,
        String cursor,
        Integer limit) {
}
