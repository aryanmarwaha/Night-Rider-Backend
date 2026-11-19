package in.theriders.platform.web.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * What every service needs to *validate* requests, bound from {@code theriders.security.*} (config/security.properties).
 * The signing secret is the same value identity signs with ({@code THERIDERS_ACCESS_TOKEN_SECRET}).
 */
@ConfigurationProperties(prefix = "theriders.security")
public record SecurityProperties(
        AccessTokenProperties accessToken,
        @DefaultValue CorsProperties cors) {

    /** {@code secret}: HMAC-SHA256 key, at least 32 bytes. */
    public record AccessTokenProperties(String secret, String issuer, String audience) {
    }

    /** Browser origins allowed to call the API. Empty = no cross-origin browser access (mobile apps don't need CORS). */
    public record CorsProperties(@DefaultValue List<String> allowedOrigins) {
    }
}
