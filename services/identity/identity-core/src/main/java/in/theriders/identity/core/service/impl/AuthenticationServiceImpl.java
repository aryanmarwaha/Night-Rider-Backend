package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.config.LoginFlowVariant;
import in.theriders.identity.core.model.AuthErrors.AuthenticationFailedException;
import in.theriders.identity.core.model.AuthErrors.GoogleEmailNotVerifiedException;
import in.theriders.identity.core.model.AuthErrors.InvalidCredentialsException;
import in.theriders.identity.core.model.AuthErrors.InvalidCurrentPasswordException;
import in.theriders.identity.core.model.AuthErrors.InvalidIdentifierTypeException;
import in.theriders.identity.core.model.AuthErrors.LoginFlowDisabledException;
import in.theriders.identity.core.model.AuthErrors.OtpAttemptsExceededException;
import in.theriders.identity.core.model.AuthErrors.OtpDeliveryFailedException;
import in.theriders.identity.core.model.AuthErrors.OtpExpiredException;
import in.theriders.identity.core.model.AuthErrors.OtpInvalidException;
import in.theriders.identity.core.model.AuthErrors.OtpLoginRequiredException;
import in.theriders.identity.core.model.AuthErrors.OtpNotFoundException;
import in.theriders.identity.core.model.AuthErrors.PasswordLoginRequiredException;
import in.theriders.identity.core.model.AuthenticationResult;
import in.theriders.identity.core.model.GoogleIdentity;
import in.theriders.identity.core.model.IdentifierType;
import in.theriders.identity.core.model.IdentifyResult;
import in.theriders.identity.core.model.IdentifyWithOtpResult;
import in.theriders.identity.core.model.IssuedOtp;
import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.model.Step1Context;
import in.theriders.identity.core.persistence.entity.ExternalIdentityEntity;
import in.theriders.identity.core.persistence.entity.OtpPurpose;
import in.theriders.identity.core.persistence.repository.ExternalIdentityRepository;
import in.theriders.identity.core.service.AccessTokenService;
import in.theriders.identity.core.service.AuthenticationService;
import in.theriders.identity.core.service.GoogleIdTokenVerifier;
import in.theriders.identity.core.service.IdentifierNormalizer;
import in.theriders.identity.core.service.OtpService;
import in.theriders.identity.core.service.PasswordService;
import in.theriders.identity.core.service.Step1TokenService;
import in.theriders.user.api.model.RegisterUserCommand;
import in.theriders.user.api.model.UserAccount;
import in.theriders.user.api.model.UserAlreadyExistsException;
import in.theriders.user.api.service.UserLookupService;
import in.theriders.user.api.service.UserRegistrationService;
import in.theriders.user.api.service.UserVerificationService;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Orchestrates every sign-in flow. Talks to the user service only through its public services
 * (lookup, registration, verification) and keeps credentials, OTP challenges and provider mappings in identity.
 * Methods are intentionally not wrapped in one big transaction: each step commits on its own, so a
 * concurrent-registration conflict can be recovered from by re-reading the winner.
 */
@Service
public class AuthenticationServiceImpl implements AuthenticationService {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationServiceImpl.class);
    private static final String GOOGLE = "GOOGLE";

    private final IdentifierNormalizer normalizer;
    private final Step1TokenService step1TokenService;
    private final AccessTokenService accessTokenService;
    private final PasswordService passwords;
    private final OtpService otps;
    private final GoogleIdTokenVerifier google;
    private final ExternalIdentityRepository externalIdentitiesRepository;
    private final UserLookupService userLookupService;
    private final UserRegistrationService userRegistrationService;
    private final UserVerificationService userVerificationService;
    private final Clock clock;
    private final LoginFlowVariant loginFlow;

    public AuthenticationServiceImpl(IdentifierNormalizer normalizer,
                                     Step1TokenService step1TokenService,
                                     AccessTokenService accessTokenService,
                                     PasswordService passwords,
                                     OtpService otps,
                                     GoogleIdTokenVerifier google,
                                     ExternalIdentityRepository externalIdentitiesRepository,
                                     UserLookupService userLookupService,
                                     UserRegistrationService userRegistrationService,
                                     UserVerificationService userVerificationService,
                                     Clock clock,
                                     IdentityProperties properties) {
        this.normalizer = normalizer;
        this.step1TokenService = step1TokenService;
        this.accessTokenService = accessTokenService;
        this.passwords = passwords;
        this.otps = otps;
        this.google = google;
        this.externalIdentitiesRepository = externalIdentitiesRepository;
        this.userLookupService = userLookupService;
        this.userRegistrationService = userRegistrationService;
        this.userVerificationService = userVerificationService;
        this.clock = clock;
        this.loginFlow = properties.loginFlow().variant();
        log.info("auth.login_flow.variant={} ({})", loginFlow.number(), loginFlow);
    }

    // ---- Step 1 -------------------------------------------------------------------------------------------

    /**
     * Unknown identifiers and passwordless accounts both return {@code isPasswordSet=false} and continue with OTP,
     * so the response does not distinguish "no account" from "passwordless account". No account is created here.
     */
    @Override
    public IdentifyResult identify(String rawType, String rawIdentifier) {
        return doIdentify(rawType, rawIdentifier);
    }

    @Override
    public IdentifyWithOtpResult identifyAndSendOtp(String rawType, String rawIdentifier) {
        if (!loginFlow.autoSendEnabled()) throw new LoginFlowDisabledException();
        IdentifyResult identified = doIdentify(rawType, rawIdentifier);
        if (identified.isPasswordSet()) return new IdentifyWithOtpResult(identified, null);
        Step1Context flow = step1TokenService.validate(identified.step1Token().value());
        IssuedOtp otp;
        try {
            otp = otps.issue(flow, OtpPurpose.LOGIN, false);
        } catch (OtpDeliveryFailedException ex) {
            otp = null; // already logged by OtpService; the client can retry via /otp/resend
        }
        return new IdentifyWithOtpResult(identified, otp);
    }

    private IdentifyResult doIdentify(String rawType, String rawIdentifier) {
        IdentifierType type = IdentifierType.fromValue(rawType).orElseThrow(InvalidIdentifierTypeException::new);
        NormalizedIdentifier identifier = normalizer.normalize(type, rawIdentifier);
        boolean passwordSet = findAccount(identifier)
                .filter(UserAccount::isActive)
                .map(account -> passwords.hasPassword(account.id()))
                .orElse(false);
        log.info("auth.identify type={} identifier={}", type.value(), identifier.masked());
        return new IdentifyResult(passwordSet, step1TokenService.issue(identifier));
    }

    // ---- Step 2A: password ---------------------------------------------------------------------------------

    @Override
    public AuthenticationResult loginWithPassword(String step1Token, String password) {
        Step1Context flow = step1TokenService.validate(step1Token);
        Optional<UserAccount> found = findAccount(flow.identifier()).filter(UserAccount::isActive);
        if (found.isEmpty()) {
            passwords.simulateVerification(password);
            log.info("auth.password.failed identifier={} reason=no_active_account", flow.identifier().masked());
            throw new InvalidCredentialsException();
        }
        UserAccount account = found.get();
        if (!passwords.hasPassword(account.id())) {
            // Explicit: never fall back to OTP silently.
            throw new OtpLoginRequiredException();
        }
        if (!passwords.verify(account.id(), password)) {
            log.info("auth.password.failed userId={} reason=bad_password", account.id());
            throw new InvalidCredentialsException();
        }
        return success(account, false, "password");
    }

    // ---- Step 2B: OTP --------------------------------------------------------------------------------------

    @Override
    public IssuedOtp requestOtp(String step1Token, boolean resend) {
        Step1Context flow = step1TokenService.validate(step1Token);
        if (hasActivePasswordAccount(flow.identifier())) {
            // Password-enabled accounts must use the password path; OTP is not an implicit fallback.
            throw new PasswordLoginRequiredException();
        }
        // Deactivated accounts still get a code sent; verification below fails generically for them.
        // This keeps request responses identical regardless of account state.
        return otps.issue(flow, OtpPurpose.LOGIN, resend);
    }

    @Override
    public AuthenticationResult verifyOtp(String step1Token, String code) {
        Step1Context flow = step1TokenService.validate(step1Token);
        Optional<UserAccount> existing = findAccount(flow.identifier());
        if (existing.isPresent() && existing.get().isActive() && passwords.hasPassword(existing.get().id())) {
            throw new PasswordLoginRequiredException();
        }

        switch (otps.verify(flow, OtpPurpose.LOGIN, code)) {
            case VERIFIED -> { }
            case INVALID -> throw new OtpInvalidException();
            case EXPIRED -> throw new OtpExpiredException();
            case ATTEMPTS_EXCEEDED -> throw new OtpAttemptsExceededException();
            case NOT_FOUND -> throw new OtpNotFoundException();
        }

        if (existing.isPresent()) {
            UserAccount account = existing.get();
            if (!account.isActive()) {
                log.info("auth.otp.failed userId={} reason=account_inactive", account.id());
                throw new AuthenticationFailedException();
            }
            markVerified(account.id(), flow.identifier().type());
            return success(reload(account.id()), false, "otp");
        }

        // Registration policy: a new account is created only after the OTP was verified.
        RegisterUserCommand command = switch (flow.identifier().type()) {
            case EMAIL -> RegisterUserCommand.verifiedEmail(flow.identifier().value());
            case PHONE -> RegisterUserCommand.verifiedPhone(flow.identifier().value());
        };
        try {
            return success(userRegistrationService.register(command), true, "otp");
        } catch (UserAlreadyExistsException ex) {
            // Lost a race with a concurrent first-time sign-in for the same identifier: use the winner.
            UserAccount winner = findAccount(flow.identifier())
                    .filter(UserAccount::isActive)
                    .orElseThrow(AuthenticationFailedException::new);
            if (passwords.hasPassword(winner.id())) throw new PasswordLoginRequiredException();
            markVerified(winner.id(), flow.identifier().type());
            return success(reload(winner.id()), false, "otp");
        }
    }

    // ---- Google --------------------------------------------------------------------------------------------

    /**
     * Resolution order: existing Google mapping (by stable subject) → existing user with the same
     * Google-verified email (auto-linked, per product policy) → new user.
     */
    @Override
    public AuthenticationResult loginWithGoogle(String idToken) {
        GoogleIdentity identity = google.verify(idToken);

        Optional<ExternalIdentityEntity> mapping = externalIdentitiesRepository.findByProviderAndSubject(GOOGLE, identity.subject());
        if (mapping.isPresent()) {
            UserAccount user = userLookupService.findById(mapping.get().getUserId())
                    .filter(UserAccount::isActive)
                    .orElseThrow(AuthenticationFailedException::new);
            touch(mapping.get(), identity);
            return success(user, false, "google");
        }

        // Only a Google-verified email is trusted for linking or for populating the new account.
        Optional<String> verifiedEmail = Optional.ofNullable(identity.email())
                .filter(email -> identity.emailVerified())
                .flatMap(normalizer::normalizeEmail);

        Optional<UserAccount> existing = verifiedEmail.flatMap(userLookupService::findByEmail);
        if (existing.isPresent()) {
            if (!existing.get().isActive()) throw new AuthenticationFailedException();
            UUID linkedUserId = link(existing.get().id(), identity);
            userVerificationService.markEmailVerified(linkedUserId);
            log.info("auth.google.linked userId={}", linkedUserId);
            return success(reload(linkedUserId), false, "google");
        }

        // A new account needs a contact identifier; Google accounts without a verified email can't register.
        String email = verifiedEmail.orElseThrow(GoogleEmailNotVerifiedException::new);

        UserAccount user;
        boolean isNew;
        try {
            user = userRegistrationService.register(new RegisterUserCommand(
                    email, null, true, false,
                    identity.givenName(),
                    identity.familyName(),
                    identity.name() != null ? identity.name() : identity.givenName()));
            isNew = true;
        } catch (UserAlreadyExistsException ex) {
            user = userLookupService.findByEmail(email)
                    .filter(UserAccount::isActive)
                    .orElseThrow(AuthenticationFailedException::new);
            isNew = false;
        }
        UUID linkedUserId = link(user.id(), identity);
        return success(reload(linkedUserId), isNew && linkedUserId.equals(user.id()), "google");
    }

    // ---- Password setup ------------------------------------------------------------------------------------

    /**
     * Authenticated. Sets a password for a passwordless account, or changes it when {@code currentPassword} matches.
     * After this, the account signs in with its password (OTP login is no longer offered for it).
     */
    @Override
    public void setPassword(UUID userId, String currentPassword, String newPassword) {
        UserAccount user = userLookupService.findById(userId)
                .filter(UserAccount::isActive)
                .orElseThrow(AuthenticationFailedException::new);
        if (passwords.hasPassword(user.id())) {
            if (currentPassword == null || currentPassword.isEmpty() || !passwords.verify(user.id(), currentPassword)) {
                throw new InvalidCurrentPasswordException();
            }
        }
        passwords.setPassword(user.id(), newPassword);
        log.info("auth.password.set userId={}", user.id());
    }

    // ---- helpers -------------------------------------------------------------------------------------------

    private Optional<UserAccount> findAccount(NormalizedIdentifier identifier) {
        return switch (identifier.type()) {
            case EMAIL -> userLookupService.findByEmail(identifier.value());
            case PHONE -> userLookupService.findByPhoneNumber(identifier.value());
        };
    }

    private boolean hasActivePasswordAccount(NormalizedIdentifier identifier) {
        return findAccount(identifier)
                .filter(UserAccount::isActive)
                .map(account -> passwords.hasPassword(account.id()))
                .orElse(false);
    }

    private void markVerified(UUID userId, IdentifierType type) {
        switch (type) {
            case EMAIL -> userVerificationService.markEmailVerified(userId);
            case PHONE -> userVerificationService.markPhoneVerified(userId);
        }
    }

    private UserAccount reload(UUID userId) {
        return userLookupService.findById(userId).orElseThrow(AuthenticationFailedException::new);
    }

    /** Creates the Google mapping; if a concurrent request created it first, returns the mapped user instead. */
    private UUID link(UUID userId, GoogleIdentity identity) {
        Instant now = clock.instant();
        try {
            return externalIdentitiesRepository.saveAndFlush(
                    new ExternalIdentityEntity(userId, GOOGLE, identity.subject(), identity.email(), now)).getUserId();
        } catch (DataIntegrityViolationException ex) {
            return externalIdentitiesRepository.findByProviderAndSubject(GOOGLE, identity.subject())
                    .map(ExternalIdentityEntity::getUserId)
                    // user already linked to a different Google account
                    .orElseThrow(AuthenticationFailedException::new);
        }
    }

    private void touch(ExternalIdentityEntity mapping, GoogleIdentity identity) {
        mapping.setLastLoginAt(clock.instant());
        mapping.setProviderEmail(identity.email());
        externalIdentitiesRepository.save(mapping);
    }

    private AuthenticationResult success(UserAccount user, boolean isNewUser, String method) {
        log.info("auth.login.success method={} userId={} newUser={}", method, user.id(), isNewUser);
        return new AuthenticationResult(accessTokenService.issue(user.id()), user, isNewUser);
    }
}
