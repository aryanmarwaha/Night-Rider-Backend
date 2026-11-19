package in.theriders.notification.core.service;

import in.theriders.notification.api.model.Notification;

/** Delivers EMAIL notifications. Internal to the notification service; callers use NotificationService. */
public interface EmailSender {

    /** @throws in.theriders.notification.api.model.NotificationDeliveryException if the email could not be sent */
    void send(Notification notification);
}
