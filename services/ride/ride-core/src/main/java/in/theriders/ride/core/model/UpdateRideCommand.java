package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;

/**
 * Partial update; null = unchanged. An empty description clears it. {@code maxParticipants = 0} removes the limit.
 */
public record UpdateRideCommand(
        String title,
        String description,
        VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        Instant startsAt,
        String timeZone,
        Integer estimatedDurationMinutes,
        Integer maxParticipants) {
}
