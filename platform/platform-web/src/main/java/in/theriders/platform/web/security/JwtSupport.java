package in.theriders.platform.web.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Predicate;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

/** JWT helpers shared by token validation (resource server) and identity's token services. */
public final class JwtSupport {

    private static final int MIN_SECRET_BYTES = 32;

    private JwtSupport() {
    }

    public static SecretKey hmacKey(String secret, String propertyName) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(propertyName + " must be at least " + MIN_SECRET_BYTES
                    + " bytes (got " + bytes.length + "). "
                    + "Set its environment variable to a random value, e.g. the output of: openssl rand -base64 48");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    public static OAuth2TokenValidator<Jwt> timestampValidator(Clock clock) {
        JwtTimestampValidator validator = new JwtTimestampValidator(Duration.ofSeconds(30));
        validator.setClock(clock);
        return validator;
    }

    public static OAuth2TokenValidator<Jwt> audienceValidator(String audience) {
        return claimValidator(JwtClaimNames.AUD, aud -> aud instanceof Collection<?> values && values.contains(audience));
    }

    public static OAuth2TokenValidator<Jwt> claimEquals(String claim, String expected) {
        return claimValidator(claim, value -> value != null && Objects.equals(value.toString(), expected));
    }

    /**
     * Null-safe claim check: a missing claim is passed to {@code test} as null and fails unless the test accepts it.
     */
    public static OAuth2TokenValidator<Jwt> claimValidator(String claim, Predicate<Object> test) {
        return jwt -> test.test(jwt.getClaims().get(claim))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The " + claim + " claim is not valid", null));
    }
}
