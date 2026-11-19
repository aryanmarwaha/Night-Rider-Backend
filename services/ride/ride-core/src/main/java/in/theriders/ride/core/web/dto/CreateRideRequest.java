package in.theriders.ride.core.web.dto;

import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** {@code conversation} is optional: omit it for a ride without a chat. */
public record CreateRideRequest(
        @NotBlank @Size(min = 3, max = 100) String title,
        @Size(max = 2000) String description,
        @NotNull VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        @NotNull Instant startsAt,
        @NotBlank @Size(max = 64) String timeZone,
        @Positive @Max(10_080) Integer estimatedDurationMinutes,
        @Min(2) @Max(500) Integer maxParticipants,
        @NotNull @Valid RouteRequest route,
        @Valid ConversationLinkRequest conversation) {
}
