package in.theriders.notification.core.service;

import in.theriders.notification.api.model.PushMessage;
import java.util.Collection;
import java.util.Set;

/** Delivers one push to device tokens. Implementations: FCM, or a no-op when push isn't configured. */
public interface PushSender {

    /** @return the tokens the provider reported as permanently invalid (to be deleted). */
    Set<String> send(Collection<String> tokens, PushMessage message);

    boolean isEnabled();
}
