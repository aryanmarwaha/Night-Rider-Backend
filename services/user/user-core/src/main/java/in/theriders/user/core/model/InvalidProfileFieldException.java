package in.theriders.user.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidProfileFieldException extends ApiException {

    public InvalidProfileFieldException(String field, String reason) {
        super(HttpStatus.BAD_REQUEST, "INVALID_PROFILE_FIELD", field + " " + reason);
    }
}
