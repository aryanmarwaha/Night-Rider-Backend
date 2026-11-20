package in.theriders.user.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidUsernameException extends ApiException {

    public InvalidUsernameException(String reason) {
        super(HttpStatus.BAD_REQUEST, "INVALID_USERNAME", reason);
    }
}
