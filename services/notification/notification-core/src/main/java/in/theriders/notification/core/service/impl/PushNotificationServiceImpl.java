package in.theriders.notification.core.service.impl;

import in.theriders.notification.api.model.PushMessage;
import in.theriders.notification.api.service.PushNotificationService;
import in.theriders.notification.core.persistence.entity.UserDeviceEntity;
import in.theriders.notification.core.persistence.repository.UserDeviceRepository;
import in.theriders.notification.core.service.PushSender;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Looks up the users' devices and hands the message to the {@link PushSender}, off the caller's thread. */
@Service
public class PushNotificationServiceImpl implements PushNotificationService {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationServiceImpl.class);

    private final UserDeviceRepository devices;
    private final PushSender sender;
    private final TransactionTemplate transactions;

    public PushNotificationServiceImpl(UserDeviceRepository devices, PushSender sender, TransactionTemplate transactions) {
        this.devices = devices;
        this.sender = sender;
        this.transactions = transactions;
    }

    @Async
    @Override
    public void sendToUsers(Collection<UUID> userIds, PushMessage message) {
        if (userIds.isEmpty()) return;
        if (!sender.isEnabled()) {
            log.debug("push.skipped type={} reason=disabled recipients={}", message.type(), userIds.size());
            return;
        }
        try {
            List<String> tokens = devices.findByUserIdIn(userIds).stream().map(UserDeviceEntity::getPushToken).toList();
            if (tokens.isEmpty()) return;
            Set<String> invalid = sender.send(tokens, message);
            if (!invalid.isEmpty()) {
                Integer removed = transactions.execute(status -> devices.deleteByPushTokens(invalid));
                log.info("push.tokens_removed count={}", removed);
            }
            log.info("push.sent type={} devices={}", message.type(), tokens.size());
        } catch (RuntimeException ex) {
            log.warn("push.failed type={} reason={}", message.type(), ex.getClass().getSimpleName());
        }
    }
}
