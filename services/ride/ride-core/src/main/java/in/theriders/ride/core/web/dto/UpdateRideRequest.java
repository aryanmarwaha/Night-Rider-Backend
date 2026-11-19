package in.theriders.ride.core.web.dto;

import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Partial update; omitted fields are unchanged. {@code maxParticipants: 0} removes the limit. */
public record UpdateRideRequest(
        @Size(min = 3, max = 100) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String title,
        @Size(max = 2000) String description,
        VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        Instant startsAt,
        @Size(max = 64) String timeZone,
        @Positive @Max(10_080) Integer estimatedDurationMinutes,
        @Min(0) @Max(500) Integer maxParticipants) {
}
