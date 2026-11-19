package in.theriders.user.api.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends ApiException {

    public UserAlreadyExistsException() {
        super(HttpStatus.CONFLICT, "USER_ALREADY_EXISTS", "An account with this identifier already exists.");
    }
}
