package in.theriders.identity.core.service;

import in.theriders.identity.core.model.IssuedStep1Token;
import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.model.Step1Context;

/** Issues and validates the short-lived, purpose-bound Step 1 token returned by {@code /identify}. */
public interface Step1TokenService {

    IssuedStep1Token issue(NormalizedIdentifier identifier);

    /** Validates signature, expiry, issuer, audience and purpose. @throws AuthErrors.InvalidStep1TokenException */
    Step1Context validate(String token);
}
