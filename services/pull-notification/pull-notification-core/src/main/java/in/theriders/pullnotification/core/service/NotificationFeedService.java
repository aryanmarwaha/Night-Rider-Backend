package in.theriders.pullnotification.core.service;

import in.theriders.pullnotification.api.model.BadgeTarget;
import in.theriders.pullnotification.core.model.NotificationPage;
import in.theriders.pullnotification.core.model.NotificationSummary;
import java.util.Locale;
import java.util.UUID;

/** The caller's notification feed. {@code userId} is always the caller. */
public interface NotificationFeedService {

    NotificationPage page(UUID userId, Locale locale, String cursor, Integer limit);

    NotificationSummary summary(UUID userId);

    /** Idempotent; someone else's id is ignored. */
    void markRead(UUID userId, UUID notificationId);

    void markAllRead(UUID userId);

    /** The rider opened {@code target}'s tab: its dot goes away (the bell stays until read). BELL is rejected. */
    void clearBadge(UUID userId, BadgeTarget target);
}
