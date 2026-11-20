package in.theriders.identity.core.web;

import in.theriders.identity.core.model.AuthenticationResult;
import in.theriders.identity.core.model.IdentifyResult;
import in.theriders.identity.core.model.IdentifyWithOtpResult;
import in.theriders.identity.core.model.IssuedOtp;
import in.theriders.identity.core.service.AuthenticationService;
import in.theriders.identity.core.service.PasswordService;
import in.theriders.identity.core.web.dto.AuthResponse;
import in.theriders.identity.core.web.dto.AuthenticatedUser;
import in.theriders.identity.core.web.dto.GoogleLoginRequest;
import in.theriders.identity.core.web.dto.IdentifyRequest;
import in.theriders.identity.core.web.dto.IdentifyResponse;
import in.theriders.identity.core.web.dto.IdentifyWithOtpResponse;
import in.theriders.identity.core.web.dto.OtpRequestResponse;
import in.theriders.identity.core.web.dto.OtpVerifyRequest;
import in.theriders.identity.core.web.dto.PasswordLoginRequest;
import in.theriders.identity.core.web.dto.PasswordStatusResponse;
import in.theriders.identity.core.web.dto.SetPasswordRequest;
import in.theriders.identity.core.web.dto.Step1TokenRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthControllerV1 {

    private final AuthenticationService authService;
    private final PasswordService passwords;

    public AuthControllerV1(AuthenticationService authService, PasswordService passwords) {
        this.authService = authService;
        this.passwords = passwords;
    }

    /** Step 1: identify the account and get a short-lived Step 1 token. */
    @PostMapping("/identify")
    public IdentifyResponse identify(@Valid @RequestBody IdentifyRequest request) {
        IdentifyResult result = authService.identify(request.identifierType(), request.identifier());
        return new IdentifyResponse(
                result.isPasswordSet(), result.step1Token().value(), result.step1Token().expiresAt());
    }

    /**
     * Step 1 + OTP in one call (A/B variant). Same request as {@code /identify}; if the account has no password,
     * a login code is sent immediately and {@code otpSent=true}.
     */
    @PostMapping("/identify/send-otp")
    public IdentifyWithOtpResponse identifyAndSendOtp(@Valid @RequestBody IdentifyRequest request) {
        IdentifyWithOtpResult result = authService.identifyAndSendOtp(request.identifierType(), request.identifier());
        IssuedOtp otp = result.otp();
        return new IdentifyWithOtpResponse(
                result.identify().isPasswordSet(),
                result.identify().step1Token().value(),
                result.identify().step1Token().expiresAt(),
                otp != null,
                otp != null ? otp.expiresIn().toSeconds() : null,
                otp != null ? otp.resendAvailableIn().toSeconds() : null);
    }

    /** Step 2A: password login. */
    @PostMapping("/verify/password")
    public AuthResponse verifyPassword(@Valid @RequestBody PasswordLoginRequest request) {
        return toResponse(authService.loginWithPassword(request.step1Token(), request.password()));
    }

    /** Step 2B: send a code to the identifier inside the Step 1 token. */
    @PostMapping("/otp/request")
    public OtpRequestResponse requestOtp(@Valid @RequestBody Step1TokenRequest request) {
        return otpResponse(authService.requestOtp(request.step1Token(), false));
    }

    @PostMapping("/otp/resend")
    public OtpRequestResponse resendOtp(@Valid @RequestBody Step1TokenRequest request) {
        return otpResponse(authService.requestOtp(request.step1Token(), true));
    }

    @PostMapping("/otp/verify")
    public AuthResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return toResponse(authService.verifyOtp(request.step1Token(), request.otp().trim()));
    }

    /** Google sign-in for the Android app: submit the Google ID token. */
    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest request) {
        return toResponse(authService.loginWithGoogle(request.idToken()));
    }

    /** Authenticated: whether the caller has a password, so Settings shows "Change" or "Set" password. */
    @GetMapping("/password")
    public PasswordStatusResponse passwordStatus(@AuthenticationPrincipal Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject == null) throw new IllegalStateException("Access token has no subject");
        return new PasswordStatusResponse(passwords.hasPassword(UUID.fromString(subject)));
    }

    /** Authenticated: set a first password (passwordless accounts) or change it (requires currentPassword). */
    @PostMapping("/set-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SetPasswordRequest request) {
        String subject = jwt.getSubject();
        if (subject == null) throw new IllegalStateException("Access token has no subject");
        authService.setPassword(UUID.fromString(subject), request.currentPassword(), request.newPassword());
    }

    private static OtpRequestResponse otpResponse(IssuedOtp issued) {
        return new OtpRequestResponse(
                "If the account is eligible, a verification code has been sent.",
                issued.expiresIn().toSeconds(),
                issued.resendAvailableIn().toSeconds());
    }

    private static AuthResponse toResponse(AuthenticationResult result) {
        return new AuthResponse(
                result.accessToken().value(),
                "Bearer",
                result.accessToken().expiresInSeconds(),
                result.isNewUser(),
                AuthenticatedUser.from(result.user()));
    }
}
