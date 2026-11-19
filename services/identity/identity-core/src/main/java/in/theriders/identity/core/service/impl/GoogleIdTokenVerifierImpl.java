package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.model.AuthErrors.GoogleSignInUnavailableException;
import in.theriders.identity.core.model.AuthErrors.InvalidGoogleTokenException;
import in.theriders.identity.core.model.GoogleIdentity;
import in.theriders.identity.core.service.GoogleIdTokenVerifier;
import in.theriders.platform.web.security.JwtSupport;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.function.SingletonSupplier;

/**
 * Validates Google ID tokens obtained by the Android app (Credential Manager / Google Sign-In):
 * RS256 signature against Google's JWKS, issuer, audience (our client IDs), expiry and subject.
 */
@Component
public class GoogleIdTokenVerifierImpl implements GoogleIdTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(GoogleIdTokenVerifierImpl.class);

    private final Set<String> clientIds;
    private final Set<String> issuers;
    private final Supplier<JwtDecoder> decoder;

    public GoogleIdTokenVerifierImpl(IdentityProperties properties, Clock clock) {
        IdentityProperties.GoogleProperties config = properties.google();
        this.clientIds = config.clientIds().stream()
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.issuers = Set.copyOf(config.issuers());
        // Created on first use so the app starts even when Google's JWKS endpoint is unreachable.
        this.decoder = SingletonSupplier.of(() -> {
            NimbusJwtDecoder nimbusDecoder = NimbusJwtDecoder.withJwkSetUri(config.jwkSetUri()).build();
            nimbusDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(List.<OAuth2TokenValidator<Jwt>>of(
                    JwtSupport.timestampValidator(clock),
                    JwtSupport.claimValidator(JwtClaimNames.ISS, iss -> iss != null && issuers.contains(iss.toString())),
                    JwtSupport.claimValidator(JwtClaimNames.AUD, aud -> aud instanceof Collection<?> values
                            && values.stream().anyMatch(v -> v != null && clientIds.contains(v.toString()))),
                    JwtSupport.claimValidator(JwtClaimNames.SUB, sub -> sub != null && !sub.toString().isBlank()))));
            return nimbusDecoder;
        });
    }

    @Override
    public GoogleIdentity verify(String idToken) {
        if (clientIds.isEmpty()) {
            log.warn("google.sign_in.not_configured (theriders.identity.google.client-ids is empty)");
            throw new GoogleSignInUnavailableException();
        }
        Jwt jwt;
        try {
            jwt = decoder.get().decode(idToken);
        } catch (BadJwtException ex) {
            throw new InvalidGoogleTokenException();
        } catch (JwtException ex) {
            // e.g. Google's JWKS endpoint unreachable; not the client's fault.
            log.warn("google.id_token.verification_unavailable reason={}", ex.getClass().getSimpleName());
            throw new GoogleSignInUnavailableException();
        }
        String subject = jwt.getSubject();
        if (subject == null) throw new InvalidGoogleTokenException();

        Object verifiedClaim = jwt.getClaims().get("email_verified");
        boolean emailVerified = verifiedClaim instanceof Boolean b
                ? b
                : verifiedClaim instanceof String s && s.equalsIgnoreCase("true");

        return new GoogleIdentity(
                subject,
                jwt.getClaimAsString("email"),
                emailVerified,
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("name"));
    }
}
