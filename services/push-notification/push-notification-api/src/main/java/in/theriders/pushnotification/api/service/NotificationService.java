package in.theriders.pushnotification.api.service;

import in.theriders.pushnotification.api.model.Notification;
import in.theriders.pushnotification.api.model.NotificationDeliveryException;

/**
 * The single entry point for sending notifications. Any module that needs to notify someone, over any channel,
 * goes through this service; channel providers (SMTP, SMS gateway...) stay internal to the notification service.
 */
public interface NotificationService {

    /**
     * Delivers the notification synchronously, so the caller knows immediately whether it was sent
     * (e.g. an OTP flow reporting {@code otpSent}).
     *
     * @throws NotificationDeliveryException if the message could not be delivered
     */
    void send(Notification notification);
}
