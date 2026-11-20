package in.theriders.pushnotification.api.model;

/**
 * The notification could not be delivered (provider error, provider not configured, invalid recipient...).
 * The message is safe to log; it never contains the recipient or the content.
 */
public class NotificationDeliveryException extends RuntimeException {

    private final NotificationChannel channel;

    public NotificationDeliveryException(NotificationChannel channel, String message) {
        super(message);
        this.channel = channel;
    }

    public NotificationDeliveryException(NotificationChannel channel, String message, Throwable cause) {
        super(message, cause);
        this.channel = channel;
    }

    public NotificationChannel getChannel() {
        return channel;
    }
}
