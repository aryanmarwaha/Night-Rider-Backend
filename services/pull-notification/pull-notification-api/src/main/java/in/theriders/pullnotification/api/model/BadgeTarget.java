package in.theriders.pullnotification.api.model;

/**
 * Where an unread notification shows a dot in the app. {@link #BELL} applies to every notification; templates list
 * the extra places (bottom-nav tabs).
 */
public enum BadgeTarget {
    BELL,
    HOME,
    EXPLORE,
    RIDES,
    CHAT,
    PROFILE
}
