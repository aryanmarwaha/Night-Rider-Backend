package in.theriders.user.core.model;

/**
 * Add / edit a bike. On edit, null means "leave unchanged" and an empty colour clears it; {@code primary = true}
 * makes this the primary bike ({@code false} is ignored: pick another bike as primary instead).
 */
public record VehicleCommand(
        VehicleType type,
        String make,
        String model,
        Integer year,
        String colour,
        VehicleStyle style,
        Boolean primary) {
}
