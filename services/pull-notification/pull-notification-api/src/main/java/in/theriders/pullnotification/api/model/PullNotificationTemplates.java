package in.theriders.pullnotification.api.model;

/** Keys of the seeded templates (see pull-notification-core {@code notifications/templates.json}). */
public final class PullNotificationTemplates {

    /** Sent once after registration. No params. */
    public static final String GENERIC_WELCOME = "generic.welcome";

    /** Free-text announcement. Params: {@code title}, {@code body}, optional {@code link}. */
    public static final String GENERIC_ANNOUNCEMENT = "generic.announcement";

    private PullNotificationTemplates() {
    }
}
