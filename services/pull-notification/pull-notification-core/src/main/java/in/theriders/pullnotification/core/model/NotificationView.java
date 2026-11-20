package in.theriders.pullnotification.core.model;

import in.theriders.pullnotification.api.model.PullNotificationType;
import java.time.Instant;
import java.util.UUID;

/**
 * A notification rendered for its recipient (in their language).
 *
 * @param actionLabel null = no action line
 * @param deepLink    null = tapping only marks it read
 * @param actor       the rider who caused it, null for system notifications
 */
public record NotificationView(
        UUID id,
        PullNotificationType type,
        String templateKey,
        String title,
        String body,
        String actionLabel,
        String icon,
        String deepLink,
        Actor actor,
        Instant createdAt,
        boolean read) {

    public record Actor(UUID userId, String displayName) {
    }
}
