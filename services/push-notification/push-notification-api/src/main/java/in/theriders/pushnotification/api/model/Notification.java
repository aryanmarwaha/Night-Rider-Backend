package in.theriders.pushnotification.api.model;

/**
 * A message to deliver over one channel. Build it with {@link #email} or {@link #sms}.
 *
 * @param recipient email address (EMAIL) or E.164 phone number (SMS)
 * @param subject   required for EMAIL, null for SMS
 * @param textBody  plain-text body (always required; it is the SMS text and the email's text part)
 * @param htmlBody  optional HTML alternative for EMAIL, null otherwise
 */
public record Notification(
        NotificationChannel channel,
        String recipient,
        String subject,
        String textBody,
        String htmlBody) {

    public Notification {
        if (channel == null) throw new IllegalArgumentException("channel is required");
        if (recipient == null || recipient.isBlank()) throw new IllegalArgumentException("recipient is required");
        if (textBody == null || textBody.isBlank()) throw new IllegalArgumentException("textBody is required");
        if (channel == NotificationChannel.EMAIL && (subject == null || subject.isBlank())) {
            throw new IllegalArgumentException("subject is required for email");
        }
        if (channel == NotificationChannel.SMS && htmlBody != null) {
            throw new IllegalArgumentException("htmlBody is not supported for SMS");
        }
    }

    public static Notification email(String to, String subject, String textBody) {
        return new Notification(NotificationChannel.EMAIL, to, subject, textBody, null);
    }

    public static Notification email(String to, String subject, String textBody, String htmlBody) {
        return new Notification(NotificationChannel.EMAIL, to, subject, textBody, htmlBody);
    }

    public static Notification sms(String to, String text) {
        return new Notification(NotificationChannel.SMS, to, null, text, null);
    }

    /** Never prints the recipient or the content: notifications often carry codes or personal data. */
    @Override
    public String toString() {
        return "Notification(channel=" + channel + ", recipient=<redacted>, content=<redacted>)";
    }
}
