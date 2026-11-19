package in.theriders.notification.core.service.impl;

import in.theriders.notification.api.model.Notification;
import in.theriders.notification.api.model.NotificationDeliveryException;
import in.theriders.notification.api.service.NotificationService;
import in.theriders.notification.core.service.EmailSender;
import in.theriders.notification.core.service.SmsSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Routes each notification to its channel's sender and logs the outcome (recipient masked, content never logged). */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final EmailSender emailSender;
    private final SmsSender smsSender;

    public NotificationServiceImpl(EmailSender emailSender, SmsSender smsSender) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
    }

    @Override
    public void send(Notification notification) {
        String recipient = Recipients.mask(notification);
        try {
            switch (notification.channel()) {
                case EMAIL -> emailSender.send(notification);
                case SMS -> smsSender.send(notification);
            }
        } catch (NotificationDeliveryException ex) {
            log.warn("notification.failed channel={} recipient={} reason={}",
                    notification.channel(), recipient, ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            log.error("notification.failed channel={} recipient={} reason={}",
                    notification.channel(), recipient, ex.getClass().getSimpleName());
            throw new NotificationDeliveryException(notification.channel(), "Unexpected delivery error", ex);
        }
        log.info("notification.sent channel={} recipient={}", notification.channel(), recipient);
    }
}
