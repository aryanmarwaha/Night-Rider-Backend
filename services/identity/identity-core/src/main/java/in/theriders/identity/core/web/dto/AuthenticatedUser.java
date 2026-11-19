package in.theriders.identity.core.web.dto;

import in.theriders.user.api.model.UserAccount;
import java.util.UUID;

public record AuthenticatedUser(
        UUID id, String email, String phoneNumber, String displayName, boolean profileComplete) {

    public static AuthenticatedUser from(UserAccount user) {
        return new AuthenticatedUser(
                user.id(), user.email(), user.phoneNumber(), user.displayName(), user.profileComplete());
    }
}
