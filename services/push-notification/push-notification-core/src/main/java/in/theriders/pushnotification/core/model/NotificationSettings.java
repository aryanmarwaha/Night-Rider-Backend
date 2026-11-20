package in.theriders.pushnotification.core.model;

/** {@code chatPush}: push for chat messages. {@code showPreview}: show the message text (else "New message"). */
public record NotificationSettings(boolean chatPush, boolean showPreview) {
}
