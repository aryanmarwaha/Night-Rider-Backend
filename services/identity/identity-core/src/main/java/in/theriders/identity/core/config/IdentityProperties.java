package in.theriders.identity.core.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** All identity settings, bound from {@code theriders.identity.*}. Secrets must come from the environment. */
@ConfigurationProperties(prefix = "theriders.identity")
public record IdentityProperties(
        TokenProperties accessToken,
        TokenProperties step1Token,
        OtpProperties otp,
        @DefaultValue GoogleProperties google,
        @DefaultValue PhoneProperties phone,
        @DefaultValue LoginFlowProperties loginFlow) {

    public IdentityProperties {
        if (accessToken.secret().equals(step1Token.secret())) {
            throw new IllegalArgumentException(
                    "theriders.identity.access-token.secret and theriders.identity.step1-token.secret must be different");
        }
        if (otp.hmacSecret().equals(accessToken.secret()) || otp.hmacSecret().equals(step1Token.secret())) {
            throw new IllegalArgumentException(
                    "theriders.identity.otp.hmac-secret must differ from the token signing secrets");
        }
    }

    /** {@code secret}: HMAC-SHA256 signing secret, at least 32 bytes. */
    public record TokenProperties(String secret, String issuer, String audience, Duration ttl) {
    }

    /**
     * {@code hmacSecret}: server-side key for the keyed hash (HMAC) stored instead of the OTP, at least 32 bytes.
     * {@code maxSendsPerFlow}: maximum number of codes that can be sent within one Step 1 flow.
     */
    public record OtpProperties(
            String hmacSecret,
            @DefaultValue("6") int length,
            @DefaultValue("5m") Duration ttl,
            @DefaultValue("30s") Duration resendCooldown,
            @DefaultValue("5") int maxAttempts,
            @DefaultValue("5") int maxSendsPerFlow) {
    }

    /** {@code clientIds}: OAuth client IDs whose ID tokens are accepted (the {@code aud} claim). */
    public record GoogleProperties(
            @DefaultValue List<String> clientIds,
            @DefaultValue("https://www.googleapis.com/oauth2/v3/certs") String jwkSetUri,
            @DefaultValue({"https://accounts.google.com", "accounts.google.com"}) List<String> issuers) {
    }

    /** {@code defaultCountryCallingCode}: applied to national numbers submitted without a "+" prefix. */
    public record PhoneProperties(@DefaultValue("91") String defaultCountryCallingCode) {
    }

    /** Which Step 1 routes are enabled. Accepts the name (e.g. {@code BOTH}) or the number ({@code 1}, {@code 2}). */
    public record LoginFlowProperties(@DefaultValue("TWO_STEP") LoginFlowVariant variant) {
    }
}
