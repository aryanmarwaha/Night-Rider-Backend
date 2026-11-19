package in.theriders.notification.core.service;

import in.theriders.notification.api.model.Notification;

/** Delivers SMS notifications. Internal to the notification service; callers use NotificationService. */
public interface SmsSender {

    /** @throws in.theriders.notification.api.model.NotificationDeliveryException if the SMS could not be sent */
    void send(Notification notification);
}
