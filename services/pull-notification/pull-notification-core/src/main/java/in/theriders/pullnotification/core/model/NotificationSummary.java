package in.theriders.pullnotification.core.model;

import in.theriders.pullnotification.api.model.BadgeTarget;
import java.util.List;

/**
 * Bell + tab dots. {@code showBadgeOn} contains BELL whenever {@code unreadCount > 0}, plus every place an unread
 * notification targets whose dot wasn't cleared yet. The app shows dots only, never the count.
 */
public record NotificationSummary(long unreadCount, List<BadgeTarget> showBadgeOn) {
}
