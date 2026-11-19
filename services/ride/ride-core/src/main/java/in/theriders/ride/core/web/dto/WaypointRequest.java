package in.theriders.ride.core.web.dto;

import in.theriders.ride.core.persistence.entity.WaypointKind;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WaypointRequest(
        @NotNull WaypointKind kind,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng,
        @Size(max = 200) String name,
        @Size(max = 300) String placeId) {
}
