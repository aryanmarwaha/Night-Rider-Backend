package in.theriders.identity.core.service.impl;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.model.IssuedAccessToken;
import in.theriders.identity.core.service.AccessTokenService;
import in.theriders.platform.web.security.JwtSupport;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/**
 * Issues the normal The Riders access JWT. Signed with its own key, its own audience and a
 * {@code token_use=access} claim, so it can never be confused with a Step 1 token (different key/audience/purpose).
 */
@Component
public class AccessTokenServiceImpl implements AccessTokenService {

    private static final String USER_ID_CLAIM = "x-user-id";
    private static final String TOKEN_USE_CLAIM = "token_use";
    private static final String TOKEN_USE = "access";

    private final IdentityProperties.TokenProperties config;
    private final Clock clock;
    private final JwtEncoder encoder;

    public AccessTokenServiceImpl(IdentityProperties properties, Clock clock) {
        this.config = properties.accessToken();
        this.clock = clock;
        SecretKey key = JwtSupport.hmacKey(config.secret(), "theriders.identity.access-token.secret");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
    }

    @Override
    public IssuedAccessToken issue(UUID userId) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(config.issuer())
                .audience(List.of(config.audience()))
                .subject(userId.toString())
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(now.plus(config.ttl()))
                .id(UUID.randomUUID().toString())
                .claim(USER_ID_CLAIM, userId.toString())
                .claim(TOKEN_USE_CLAIM, TOKEN_USE)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedAccessToken(token, config.ttl().toSeconds());
    }
}
