package in.theriders.identity.core.service;

import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.persistence.entity.OtpPurpose;
import java.time.Duration;

/** Composes the OTP message for the identifier's channel and sends it through the notification service. */
public interface OtpDispatcher {

    /** @throws in.theriders.pushnotification.api.model.NotificationDeliveryException if the code could not be sent. */
    void deliver(NormalizedIdentifier identifier, String code, OtpPurpose purpose, Duration expiresIn);
}
