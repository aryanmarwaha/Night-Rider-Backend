package in.theriders.user.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class VehicleNotFoundException extends ApiException {

    public VehicleNotFoundException() {
        super(HttpStatus.NOT_FOUND, "VEHICLE_NOT_FOUND", "Bike not found.");
    }
}
