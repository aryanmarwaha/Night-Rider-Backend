package in.theriders.pushnotification.core.service;

import in.theriders.pushnotification.api.model.Notification;

/** Delivers EMAIL notifications. Internal to the notification service; callers use NotificationService. */
public interface EmailSender {

    /** @throws in.theriders.pushnotification.api.model.NotificationDeliveryException if the email could not be sent */
    void send(Notification notification);
}
