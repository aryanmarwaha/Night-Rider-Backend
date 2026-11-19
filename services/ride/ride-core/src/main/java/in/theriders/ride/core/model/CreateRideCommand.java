package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;

/**
 * Nullable: description, difficulty, estimatedDurationMinutes, maxParticipants (unlimited), conversation (no chat).
 * visibility/joinPolicy default to PUBLIC/OPEN.
 */
public record CreateRideCommand(
        String title,
        String description,
        VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        Instant startsAt,
        String timeZone,
        Integer estimatedDurationMinutes,
        Integer maxParticipants,
        RouteInput route,
        ConversationLinkCommand conversation) {
}
