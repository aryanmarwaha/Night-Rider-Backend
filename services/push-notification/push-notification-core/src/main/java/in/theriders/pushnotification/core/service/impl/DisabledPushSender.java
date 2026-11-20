package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.api.model.PushMessage;
import in.theriders.pushnotification.core.service.PushSender;
import java.util.Collection;
import java.util.Set;

/** Used when FCM isn't configured: nothing is sent (the service logs it at debug). */
public class DisabledPushSender implements PushSender {

    @Override
    public Set<String> send(Collection<String> tokens, PushMessage message) {
        return Set.of();
    }

    @Override
    public boolean isEnabled() {
        return false;
    }
}
