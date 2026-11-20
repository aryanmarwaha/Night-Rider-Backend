package in.theriders.user.core.model;

/** Riding style of a bike; each style belongs to exactly one {@link VehicleType}. */
public enum VehicleStyle {
    STREET(VehicleType.MOTORCYCLE),
    SPORT(VehicleType.MOTORCYCLE),
    TOURING(VehicleType.MOTORCYCLE),
    ADVENTURE(VehicleType.MOTORCYCLE),
    CRUISER(VehicleType.MOTORCYCLE),
    OFF_ROAD(VehicleType.MOTORCYCLE),
    ROAD(VehicleType.BICYCLE),
    GRAVEL(VehicleType.BICYCLE),
    MOUNTAIN(VehicleType.BICYCLE),
    CITY(VehicleType.BICYCLE),
    E_BIKE(VehicleType.BICYCLE);

    private final VehicleType type;

    VehicleStyle(VehicleType type) {
        this.type = type;
    }

    public VehicleType type() {
        return type;
    }
}
