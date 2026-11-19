package in.theriders.identity.core.service;

import in.theriders.identity.core.model.AuthenticationResult;
import in.theriders.identity.core.model.IdentifyResult;
import in.theriders.identity.core.model.IdentifyWithOtpResult;
import in.theriders.identity.core.model.IssuedOtp;
import java.util.UUID;

/** Orchestrates every sign-in flow and password setup. */
public interface AuthenticationService {

    /** Step 1. Unknown and passwordless accounts both return {@code isPasswordSet=false}. Never creates accounts. */
    IdentifyResult identify(String rawType, String rawIdentifier);

    /**
     * Step 1 + OTP in one call: identifies the account and, if it has no password, immediately sends a login code
     * to the identifier. A delivery failure does not fail the call ({@code otp} is null; the client can use resend).
     */
    IdentifyWithOtpResult identifyAndSendOtp(String rawType, String rawIdentifier);

    /** Step 2A. */
    AuthenticationResult loginWithPassword(String step1Token, String password);

    /** Step 2B: send (or resend) a code to the identifier inside the Step 1 token. */
    IssuedOtp requestOtp(String step1Token, boolean resend);

    /** Step 2B: verify the code; registers a new user only after successful verification. */
    AuthenticationResult verifyOtp(String step1Token, String code);

    AuthenticationResult loginWithGoogle(String idToken);

    /** Sets a first password, or changes it when {@code currentPassword} (nullable) matches the existing one. */
    void setPassword(UUID userId, String currentPassword, String newPassword);
}
