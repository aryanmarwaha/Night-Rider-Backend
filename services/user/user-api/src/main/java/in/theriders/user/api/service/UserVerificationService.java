package in.theriders.user.api.service;

import java.util.UUID;

/** Records that a user's contact identifier has been proven (e.g. via OTP or a trusted provider). */
public interface UserVerificationService {

    void markEmailVerified(UUID userId);

    void markPhoneVerified(UUID userId);
}
