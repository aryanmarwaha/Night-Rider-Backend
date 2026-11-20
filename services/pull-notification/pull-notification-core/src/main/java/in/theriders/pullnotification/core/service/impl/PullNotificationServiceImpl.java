package in.theriders.pullnotification.core.service.impl;

import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.pullnotification.api.service.PullNotificationService;
import in.theriders.pullnotification.core.model.NotificationsCreatedEvent;
import in.theriders.pullnotification.core.persistence.entity.PullNotificationEntity;
import in.theriders.pullnotification.core.persistence.repository.PullNotificationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class PullNotificationServiceImpl implements PullNotificationService {

    private static final Logger log = LoggerFactory.getLogger(PullNotificationServiceImpl.class);
    private static final int MAX_PARAM_LENGTH = 500;

    private final PullNotificationRepository notifications;
    private final TemplateCatalog catalog;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public PullNotificationServiceImpl(PullNotificationRepository notifications, TemplateCatalog catalog,
                                       ObjectMapper objectMapper, ApplicationEventPublisher events, Clock clock) {
        this.notifications = notifications;
        this.catalog = catalog;
        this.objectMapper = objectMapper;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void notify(Collection<UUID> recipientIds, String templateKey, Map<String, String> params, UUID actorId,
                       String dedupeKey) {
        TemplateCatalog.Template template = catalog.byKey(templateKey);
        if (template == null || !template.active()) {
            throw new IllegalArgumentException("Unknown or inactive notification template: " + templateKey);
        }
        if (recipientIds == null || recipientIds.isEmpty()) return;
        String paramsJson = params == null || params.isEmpty() ? null : objectMapper.writeValueAsString(clean(params));
        Instant now = clock.instant();
        List<PullNotificationEntity> created = new ArrayList<>();
        for (UUID recipientId : new LinkedHashSet<>(recipientIds)) {
            if (dedupeKey != null && notifications.existsByRecipientIdAndDedupeKey(recipientId, dedupeKey)) continue;
            PullNotificationEntity entity = new PullNotificationEntity();
            entity.setId(TimeOrderedIds.newId());
            entity.setRecipientId(recipientId);
            entity.setTemplateId(template.id());
            entity.setTemplateKey(template.key());
            entity.setType(template.type());
            entity.setParams(paramsJson);
            entity.setActorId(actorId);
            entity.setBadgeTargets(TemplateCatalog.joinTargets(template.badgeTargets()));
            entity.setDedupeKey(dedupeKey);
            entity.setCreatedAt(now);
            entity.setExpiresAt(now.plus(Duration.ofDays(template.ttlDays())));
            created.add(entity);
        }
        if (created.isEmpty()) return;
        notifications.saveAll(created);
        events.publishEvent(new NotificationsCreatedEvent(created.stream().map(PullNotificationEntity::getId).toList()));
        log.info("pull_notifications.created template={} count={}", templateKey, created.size());
    }

    /** Params are plain text; cap their length so one bad caller can't bloat rows. */
    private static Map<String, String> clean(Map<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            if (key == null || value == null) return;
            result.put(key, value.length() > MAX_PARAM_LENGTH ? value.substring(0, MAX_PARAM_LENGTH) : value);
        });
        return result;
    }
}
