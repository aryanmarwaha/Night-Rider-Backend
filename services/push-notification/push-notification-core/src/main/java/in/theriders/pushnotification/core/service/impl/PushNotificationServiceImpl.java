package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.api.model.PushMessage;
import in.theriders.pushnotification.api.service.PushNotificationService;
import in.theriders.pushnotification.core.persistence.entity.NotificationPreferenceEntity;
import in.theriders.pushnotification.core.persistence.entity.UserDeviceEntity;
import in.theriders.pushnotification.core.persistence.repository.NotificationPreferenceRepository;
import in.theriders.pushnotification.core.persistence.repository.UserDeviceRepository;
import in.theriders.pushnotification.core.service.PushSender;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Looks up the users' devices and hands the message to the {@link PushSender}, off the caller's thread. Chat pushes
 * ({@code type} starting with {@code chat.}) respect each user's settings: none when chat push is off, the neutral
 * body when previews are off.
 */
@Service
public class PushNotificationServiceImpl implements PushNotificationService {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationServiceImpl.class);

    private static final String CHAT_TYPE_PREFIX = "chat.";

    private final UserDeviceRepository devices;
    private final NotificationPreferenceRepository preferences;
    private final PushSender sender;
    private final TransactionTemplate transactions;

    public PushNotificationServiceImpl(UserDeviceRepository devices, NotificationPreferenceRepository preferences,
                                       PushSender sender, TransactionTemplate transactions) {
        this.devices = devices;
        this.preferences = preferences;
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
            List<UserDeviceEntity> all = devices.findByUserIdIn(userIds);
            if (all.isEmpty()) return;
            List<String> withPreview;
            List<String> withoutPreview = List.of();
            if (message.type() != null && message.type().startsWith(CHAT_TYPE_PREFIX)) {
                Map<UUID, NotificationPreferenceEntity> prefs = preferences
                        .findByUserIdIn(all.stream().map(UserDeviceEntity::getUserId).collect(Collectors.toSet()))
                        .stream().collect(Collectors.toMap(NotificationPreferenceEntity::getUserId, Function.identity()));
                List<UserDeviceEntity> allowed = all.stream()
                        .filter(d -> !prefs.containsKey(d.getUserId()) || prefs.get(d.getUserId()).isChatPush())
                        .toList();
                withPreview = allowed.stream()
                        .filter(d -> !prefs.containsKey(d.getUserId()) || prefs.get(d.getUserId()).isShowPreview())
                        .map(UserDeviceEntity::getPushToken).toList();
                withoutPreview = allowed.stream()
                        .filter(d -> prefs.containsKey(d.getUserId()) && !prefs.get(d.getUserId()).isShowPreview())
                        .map(UserDeviceEntity::getPushToken).toList();
            } else {
                withPreview = all.stream().map(UserDeviceEntity::getPushToken).toList();
            }
            Set<String> invalid = new HashSet<>();
            if (!withPreview.isEmpty()) invalid.addAll(sender.send(withPreview, message));
            if (!withoutPreview.isEmpty()) invalid.addAll(sender.send(withoutPreview, message.withoutPreview()));
            if (!invalid.isEmpty()) {
                Integer removed = transactions.execute(status -> devices.deleteByPushTokens(invalid));
                log.info("push.tokens_removed count={}", removed);
            }
            log.info("push.sent type={} devices={}", message.type(), withPreview.size() + withoutPreview.size());
        } catch (RuntimeException ex) {
            log.warn("push.failed type={} reason={}", message.type(), ex.getClass().getSimpleName());
        }
    }
}
