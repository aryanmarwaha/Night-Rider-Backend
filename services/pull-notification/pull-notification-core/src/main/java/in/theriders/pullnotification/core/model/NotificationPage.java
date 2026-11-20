package in.theriders.pullnotification.core.model;

import in.theriders.pullnotification.api.model.BadgeTarget;
import java.util.List;

/** {@code GET /notifications}: one page plus the current summary, so the bell and the list agree. */
public record NotificationPage(
        List<NotificationView> items,
        String nextCursor,
        long unreadCount,
        List<BadgeTarget> showBadgeOn) {
}
