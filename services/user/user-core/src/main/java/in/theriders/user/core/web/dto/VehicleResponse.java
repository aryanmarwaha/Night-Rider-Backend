package in.theriders.user.core.web.dto;

import in.theriders.user.core.model.VehicleStyle;
import in.theriders.user.core.model.VehicleType;
import in.theriders.user.core.persistence.entity.VehicleEntity;
import java.util.UUID;

public record VehicleResponse(
        UUID id, VehicleType type, String make, String model, Integer year, String colour, VehicleStyle style,
        boolean primary) {

    public static VehicleResponse from(VehicleEntity vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getType(), vehicle.getMake(), vehicle.getModel(),
                vehicle.getYear(), vehicle.getColour(), vehicle.getStyle(), vehicle.isPrimary());
    }
}
