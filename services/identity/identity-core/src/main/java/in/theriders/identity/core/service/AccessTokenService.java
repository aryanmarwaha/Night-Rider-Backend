package in.theriders.identity.core.service;

import in.theriders.identity.core.model.IssuedAccessToken;
import java.util.UUID;

/**
 * Issues the normal The Riders access JWT ({@code sub} and {@code x-user-id} = internal user UUID). Validation is
 * platform-web's job ({@code SecurityConfig.accessTokenJwtDecoder}), so every service can check tokens itself.
 */
public interface AccessTokenService {

    IssuedAccessToken issue(UUID userId);
}
