package in.theriders.pushnotification.core.service;

import in.theriders.pushnotification.api.model.Notification;

/** Delivers SMS notifications. Internal to the notification service; callers use NotificationService. */
public interface SmsSender {

    /** @throws in.theriders.pushnotification.api.model.NotificationDeliveryException if the SMS could not be sent */
    void send(Notification notification);
}
