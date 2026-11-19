package in.theriders.identity.core.service;

import in.theriders.identity.core.model.AuthErrors;
import in.theriders.identity.core.model.GoogleIdentity;

/** Validates a Google ID token (signature, issuer, audience, expiry, subject) and extracts the identity. */
public interface GoogleIdTokenVerifier {

    /** @throws AuthErrors.InvalidGoogleTokenException or AuthErrors.GoogleSignInUnavailableException */
    GoogleIdentity verify(String idToken);
}
