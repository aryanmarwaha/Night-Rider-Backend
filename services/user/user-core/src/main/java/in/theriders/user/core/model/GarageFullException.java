package in.theriders.user.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class GarageFullException extends ApiException {

    public GarageFullException(int max) {
        super(HttpStatus.CONFLICT, "GARAGE_FULL", "You can keep up to " + max + " bikes in your garage.");
    }
}
