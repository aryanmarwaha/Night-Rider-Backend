package in.theriders.identity.core.model;

import in.theriders.user.api.model.UserAccount;

public record AuthenticationResult(IssuedAccessToken accessToken, UserAccount user, boolean isNewUser) {
}
