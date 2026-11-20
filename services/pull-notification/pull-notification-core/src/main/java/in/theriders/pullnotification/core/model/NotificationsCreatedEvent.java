package in.theriders.pullnotification.core.model;

import java.util.List;
import java.util.UUID;

/** Internal: notifications were created in this transaction; after commit the app gets an FCM nudge. */
public record NotificationsCreatedEvent(List<UUID> notificationIds) {
}
