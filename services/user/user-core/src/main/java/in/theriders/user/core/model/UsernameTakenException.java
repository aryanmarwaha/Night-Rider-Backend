package in.theriders.user.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public class UsernameTakenException extends ApiException {

    public UsernameTakenException() {
        super(HttpStatus.CONFLICT, "USERNAME_TAKEN", "That username is already taken.");
    }
}
