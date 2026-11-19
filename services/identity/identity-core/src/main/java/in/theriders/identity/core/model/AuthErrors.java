package in.theriders.identity.core.model;

import in.theriders.platform.common.ApiException;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Client-facing errors of the identity service. Each has a stable {@code code} returned in the ProblemDetail body. */
public final class AuthErrors {

    private AuthErrors() {
    }

    public static class InvalidIdentifierTypeException extends ApiException {
        public InvalidIdentifierTypeException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_IDENTIFIER_TYPE", "identifierType must be 'email' or 'phone'.");
        }
    }

    public static class InvalidIdentifierException extends ApiException {
        public InvalidIdentifierException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_IDENTIFIER", "The email address or phone number is not valid.");
        }
    }

    public static class InvalidStep1TokenException extends ApiException {
        public InvalidStep1TokenException() {
            super(HttpStatus.UNAUTHORIZED, "INVALID_STEP1_TOKEN", "Your sign-in session is invalid or has expired. Please start again.");
        }
    }

    /** Generic failure: never says whether the account exists or which check failed. */
    public static class InvalidCredentialsException extends ApiException {
        public InvalidCredentialsException() {
            super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials.");
        }
    }

    public static class AuthenticationFailedException extends ApiException {
        public AuthenticationFailedException() {
            super(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_FAILED", "Authentication failed.");
        }
    }

    public static class PasswordLoginRequiredException extends ApiException {
        public PasswordLoginRequiredException() {
            super(HttpStatus.BAD_REQUEST, "PASSWORD_LOGIN_REQUIRED", "This account signs in with a password.");
        }
    }

    public static class OtpLoginRequiredException extends ApiException {
        public OtpLoginRequiredException() {
            super(HttpStatus.BAD_REQUEST, "OTP_LOGIN_REQUIRED", "This account signs in with a verification code.");
        }
    }

    public static class OtpNotRequestedException extends ApiException {
        public OtpNotRequestedException() {
            super(HttpStatus.BAD_REQUEST, "OTP_NOT_REQUESTED", "Request a verification code first.");
        }
    }

    public static class OtpInvalidException extends ApiException {
        public OtpInvalidException() {
            super(HttpStatus.UNAUTHORIZED, "OTP_INVALID", "The verification code is incorrect.");
        }
    }

    public static class OtpExpiredException extends ApiException {
        public OtpExpiredException() {
            super(HttpStatus.UNAUTHORIZED, "OTP_EXPIRED", "The verification code has expired. Request a new one.");
        }
    }

    public static class OtpNotFoundException extends ApiException {
        public OtpNotFoundException() {
            super(HttpStatus.UNAUTHORIZED, "OTP_NOT_FOUND", "No active verification code. Request a new one.");
        }
    }

    public static class OtpAttemptsExceededException extends ApiException {
        public OtpAttemptsExceededException() {
            super(HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED", "Too many incorrect attempts. Request a new code.");
        }
    }

    public static class OtpSendLimitException extends ApiException {
        public OtpSendLimitException() {
            super(HttpStatus.TOO_MANY_REQUESTS, "OTP_SEND_LIMIT", "Too many codes requested. Please start sign-in again.");
        }
    }

    public static class OtpDeliveryFailedException extends ApiException {
        public OtpDeliveryFailedException() {
            super(HttpStatus.SERVICE_UNAVAILABLE, "OTP_DELIVERY_FAILED", "We couldn't send the verification code. Please try again later.");
        }
    }

    public static class InvalidGoogleTokenException extends ApiException {
        public InvalidGoogleTokenException() {
            super(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "Google sign-in could not be verified.");
        }
    }

    public static class GoogleEmailNotVerifiedException extends ApiException {
        public GoogleEmailNotVerifiedException() {
            super(HttpStatus.BAD_REQUEST, "GOOGLE_EMAIL_NOT_VERIFIED", "Your Google account needs a verified email address to sign up.");
        }
    }

    public static class GoogleSignInUnavailableException extends ApiException {
        public GoogleSignInUnavailableException() {
            super(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_SIGN_IN_UNAVAILABLE", "Google sign-in is temporarily unavailable.");
        }
    }

    public static class InvalidCurrentPasswordException extends ApiException {
        public InvalidCurrentPasswordException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "The current password is incorrect.");
        }
    }

    /** The requested Step 1 route is switched off by {@code theriders.identity.login-flow.variant}. */
    public static class LoginFlowDisabledException extends ApiException {
        public LoginFlowDisabledException() {
            super(HttpStatus.NOT_FOUND, "LOGIN_FLOW_DISABLED", "This sign-in method is not available.");
        }
    }

    public static class OtpResendCooldownException extends ApiException {
        public OtpResendCooldownException(long retryAfterSeconds) {
            super(HttpStatus.TOO_MANY_REQUESTS, "OTP_RESEND_COOLDOWN", "Please wait before requesting another code.",
                    Map.of("Retry-After", String.valueOf(retryAfterSeconds)));
        }
    }

    public static class WeakPasswordException extends ApiException {
        public WeakPasswordException(String reason) {
            super(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", reason);
        }
    }
}
