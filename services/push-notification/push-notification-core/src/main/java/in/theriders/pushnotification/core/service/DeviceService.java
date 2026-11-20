package in.theriders.pushnotification.core.service;

import in.theriders.pushnotification.core.model.RegisterDeviceCommand;
import java.util.UUID;

/** The caller's push devices ({@code /api/v1/users/me/devices}). */
public interface DeviceService {

    /** Registers (or re-points / refreshes) a device token for the user. Idempotent. */
    void register(UUID userId, RegisterDeviceCommand command);

    /** Forgets the token for this user (logout). Idempotent. */
    void unregister(UUID userId, String pushToken);
}
