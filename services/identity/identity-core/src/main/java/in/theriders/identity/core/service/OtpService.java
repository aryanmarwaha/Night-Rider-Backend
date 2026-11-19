package in.theriders.identity.core.service;

import in.theriders.identity.core.model.IssuedOtp;
import in.theriders.identity.core.model.OtpVerificationResult;
import in.theriders.identity.core.model.Step1Context;
import in.theriders.identity.core.persistence.entity.OtpPurpose;

/** Issues, delivers and verifies purpose-bound one-time codes tied to a Step 1 flow. */
public interface OtpService {

    /** @param resend true for {@code /otp/resend} (requires an earlier code in the same flow). */
    IssuedOtp issue(Step1Context flow, OtpPurpose purpose, boolean resend);

    /** Counts the attempt and, on success, consumes the challenge atomically. */
    OtpVerificationResult verify(Step1Context flow, OtpPurpose purpose, String code);
}
