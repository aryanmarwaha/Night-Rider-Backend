package in.theriders.pushnotification.api.service;

import in.theriders.pushnotification.api.model.PushMessage;
import java.util.Collection;
import java.util.UUID;

/**
 * Push notifications to a user's registered devices (FCM). Best effort: sending happens in the background after the
 * call returns and failures are only logged — callers never wait for or depend on delivery. When push isn't
 * configured, messages are dropped (logged at debug).
 */
public interface PushNotificationService {

    void sendToUsers(Collection<UUID> userIds, PushMessage message);
}
