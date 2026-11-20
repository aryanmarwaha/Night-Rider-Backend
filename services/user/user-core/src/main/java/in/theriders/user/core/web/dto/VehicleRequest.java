package in.theriders.user.core.web.dto;

import in.theriders.user.core.model.VehicleStyle;
import in.theriders.user.core.model.VehicleType;
import jakarta.validation.constraints.Size;

/** Add (type, make, model required) or edit (all optional) a bike. */
public record VehicleRequest(
        VehicleType type,
        @Size(max = 40) String make,
        @Size(max = 60) String model,
        Integer year,
        @Size(max = 30) String colour,
        VehicleStyle style,
        Boolean primary) {
}
