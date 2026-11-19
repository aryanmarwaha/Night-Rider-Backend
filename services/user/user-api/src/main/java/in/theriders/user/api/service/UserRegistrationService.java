package in.theriders.user.api.service;

import in.theriders.user.api.model.RegisterUserCommand;
import in.theriders.user.api.model.UserAccount;
import in.theriders.user.api.model.UserAlreadyExistsException;

/**
 * Synchronous registration API. Called by the identity service after successful authentication;
 * returns the new user immediately so an access token can be issued.
 * In a future split this becomes an authenticated HTTP call to the User Service.
 */
public interface UserRegistrationService {

    /** @throws UserAlreadyExistsException if the email or phone number is already registered. */
    UserAccount register(RegisterUserCommand command);
}
