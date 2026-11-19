package in.theriders.identity.core.service.impl;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.model.AuthErrors.InvalidStep1TokenException;
import in.theriders.identity.core.model.IdentifierType;
import in.theriders.identity.core.model.IssuedStep1Token;
import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.model.Step1Context;
import in.theriders.identity.core.service.Step1TokenService;
import in.theriders.platform.web.security.JwtSupport;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/**
 * Short-lived, purpose-bound token returned by {@code /identify}. It is signed with a key that is separate from the
 * access-token key and is never accepted by the API's resource-server filter.
 * Contains only the normalised identifier, its type, the flow id and standard timestamps.
 */
@Component
public class Step1TokenServiceImpl implements Step1TokenService {

    private static final String PURPOSE_CLAIM = "purpose";
    private static final String PURPOSE = "tr_step1_auth";
    private static final String IDENTIFIER_TYPE_CLAIM = "idt";
    private static final String IDENTIFIER_CLAIM = "idf";

    private final IdentityProperties.TokenProperties config;
    private final Clock clock;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public Step1TokenServiceImpl(IdentityProperties properties, Clock clock) {
        this.config = properties.step1Token();
        this.clock = clock;
        SecretKey key = JwtSupport.hmacKey(config.secret(), "theriders.identity.step1-token.secret");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
        NimbusJwtDecoder nimbusDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        nimbusDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(List.<OAuth2TokenValidator<Jwt>>of(
                JwtSupport.timestampValidator(clock),
                new JwtIssuerValidator(config.issuer()),
                JwtSupport.audienceValidator(config.audience()),
                JwtSupport.claimEquals(PURPOSE_CLAIM, PURPOSE))));
        this.decoder = nimbusDecoder;
    }

    @Override
    public IssuedStep1Token issue(NormalizedIdentifier identifier) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(config.ttl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(config.issuer())
                .audience(List.of(config.audience()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim(PURPOSE_CLAIM, PURPOSE)
                .claim(IDENTIFIER_TYPE_CLAIM, identifier.type().value())
                .claim(IDENTIFIER_CLAIM, identifier.value())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new IssuedStep1Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expiresAt);
    }

    /** Validates signature, expiry, issuer, audience and purpose. Throws a generic error on any failure. */
    @Override
    public Step1Context validate(String token) {
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException ex) {
            throw new InvalidStep1TokenException();
        }
        IdentifierType type = IdentifierType.fromValue(jwt.getClaimAsString(IDENTIFIER_TYPE_CLAIM))
                .orElseThrow(InvalidStep1TokenException::new);
        String identifier = jwt.getClaimAsString(IDENTIFIER_CLAIM);
        String flowId = jwt.getId();
        Instant expiresAt = jwt.getExpiresAt();
        if (identifier == null || identifier.isBlank() || flowId == null || flowId.isBlank() || expiresAt == null) {
            throw new InvalidStep1TokenException();
        }
        return new Step1Context(flowId, new NormalizedIdentifier(type, identifier), expiresAt);
    }
}
