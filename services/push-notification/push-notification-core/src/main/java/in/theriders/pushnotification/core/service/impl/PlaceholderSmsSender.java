package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.api.model.Notification;
import in.theriders.pushnotification.api.model.NotificationChannel;
import in.theriders.pushnotification.api.model.NotificationDeliveryException;
import in.theriders.pushnotification.core.service.SmsSender;
import org.springframework.stereotype.Component;

/**
 * PLACEHOLDER until an SMS gateway is chosen (e.g. MSG91, Twilio, AWS SNS).
 * <p>
 * It deliberately fails instead of pretending to send, so callers (e.g. phone OTP) report a delivery error
 * rather than telling users a code was sent. To add a real provider: implement {@link SmsSender} here
 * (credentials from environment variables, never log the message text) and delete this class.
 */
@Component
public class PlaceholderSmsSender implements SmsSender {

    @Override
    public void send(Notification notification) {
        throw new NotificationDeliveryException(NotificationChannel.SMS, "SMS delivery is not implemented yet");
    }
}
