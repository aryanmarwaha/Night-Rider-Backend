package in.theriders.pullnotification.core.service.impl;

import in.theriders.pullnotification.core.config.PullNotificationProperties;
import in.theriders.pullnotification.core.model.NotificationsCreatedEvent;
import in.theriders.pullnotification.core.persistence.entity.PullNotificationEntity;
import in.theriders.pullnotification.core.persistence.repository.PullNotificationRepository;
import in.theriders.pushnotification.api.model.PushMessage;
import in.theriders.pushnotification.api.service.PushNotificationService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * After commit, nudges the recipients' phones over FCM (best effort; the app also polls):
 * <ul>
 *   <li>{@code notification.new} with the rendered text for templates with {@code alsoPush} (the app shows it);</li>
 *   <li>{@code notification.sync} (silent) for the rest, so an open app refreshes the bell at once.</li>
 * </ul>
 */
@Component
class NotificationPushDispatcher {

    static final String TYPE_NEW = "notification.new";
    static final String TYPE_SYNC = "notification.sync";
    private static final String COLLAPSE_KEY = "notifications";
    private static final TypeReference<Map<String, String>> PARAMS = new TypeReference<>() {
    };
    private static final Logger log = LoggerFactory.getLogger(NotificationPushDispatcher.class);

    private final PullNotificationRepository notifications;
    private final TemplateCatalog catalog;
    private final PushNotificationService push;
    private final ObjectMapper objectMapper;
    private final PullNotificationProperties properties;
    private final TransactionTemplate transactions;

    NotificationPushDispatcher(PullNotificationRepository notifications, TemplateCatalog catalog,
                               PushNotificationService push, ObjectMapper objectMapper,
                               PullNotificationProperties properties, TransactionTemplate transactions) {
        this.notifications = notifications;
        this.catalog = catalog;
        this.push = push;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.transactions = transactions;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onCreated(NotificationsCreatedEvent event) {
        try {
            List<PullNotificationEntity> rows = transactions.execute(status -> notifications.findAllById(event.notificationIds()));
            if (rows == null || rows.isEmpty()) return;
            Set<UUID> silent = new HashSet<>();
            for (PullNotificationEntity row : rows) {
                TemplateCatalog.Template template = catalog.byId(row.getTemplateId());
                if (template != null && template.alsoPush()) {
                    TemplateCatalog.Rendered text = catalog.render(template, properties.defaultLocale(), params(row.getParams()));
                    push.sendToUsers(List.of(row.getRecipientId()), new PushMessage(
                            TYPE_NEW, text.title(), text.body(),
                            deepLinkData(row.getId(), text.deepLink()), COLLAPSE_KEY));
                } else {
                    silent.add(row.getRecipientId());
                }
            }
            if (!silent.isEmpty()) {
                push.sendToUsers(silent, new PushMessage(TYPE_SYNC, null, null, Map.of(), COLLAPSE_KEY));
            }
        } catch (RuntimeException ex) {
            log.warn("pull_notifications.push_failed reason={}", ex.getClass().getSimpleName());
        }
    }

    private static Map<String, String> deepLinkData(UUID notificationId, String deepLink) {
        return deepLink == null
                ? Map.of("notificationId", notificationId.toString())
                : Map.of("notificationId", notificationId.toString(), "deepLink", deepLink);
    }

    private Map<String, String> params(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, PARAMS);
        } catch (JacksonException ex) {
            return Map.of();
        }
    }
}
