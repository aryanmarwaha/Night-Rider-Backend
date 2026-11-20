package in.theriders.pullnotification.core.service.impl;

import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.pullnotification.api.model.BadgeTarget;
import in.theriders.pullnotification.core.config.PullNotificationProperties;
import in.theriders.pullnotification.core.model.NotificationPage;
import in.theriders.pullnotification.core.model.NotificationSummary;
import in.theriders.pullnotification.core.model.NotificationView;
import in.theriders.pullnotification.core.model.PullNotificationErrors;
import in.theriders.pullnotification.core.persistence.entity.PullNotificationEntity;
import in.theriders.pullnotification.core.persistence.repository.PullNotificationRepository;
import in.theriders.pullnotification.core.service.NotificationFeedService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class NotificationFeedServiceImpl implements NotificationFeedService {

    private static final TypeReference<Map<String, String>> PARAMS = new TypeReference<>() {
    };

    private final PullNotificationRepository notifications;
    private final TemplateCatalog catalog;
    private final UserLookupService users;
    private final ObjectMapper objectMapper;
    private final PullNotificationProperties properties;
    private final Clock clock;

    public NotificationFeedServiceImpl(PullNotificationRepository notifications, TemplateCatalog catalog,
                                       UserLookupService users, ObjectMapper objectMapper,
                                       PullNotificationProperties properties, Clock clock) {
        this.notifications = notifications;
        this.catalog = catalog;
        this.users = users;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationPage page(UUID userId, Locale locale, String cursor, Integer limit) {
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor before = Cursor.decode(cursor);
        Instant now = clock.instant();
        List<PullNotificationEntity> rows = before == null
                ? notifications.findPage(userId, now, size + 1)
                : notifications.findPageBefore(userId, now, before.sortKey(), before.id(), size + 1);
        CursorPage<PullNotificationEntity> page = CursorPage.of(rows, size, n -> new Cursor(n.getCreatedAt(), n.getId()).encode());

        Map<UUID, UserPublicProfile> actors = users.findPublicProfiles(
                page.items().stream().map(PullNotificationEntity::getActorId).filter(Objects::nonNull).toList());
        String language = TemplateCatalog.language(locale);
        List<NotificationView> items = new ArrayList<>();
        for (PullNotificationEntity row : page.items()) {
            TemplateCatalog.Template template = catalog.byId(row.getTemplateId());
            if (template == null) continue; // template deleted from the DB by hand: skip rather than fail the page
            TemplateCatalog.Rendered text = catalog.render(template, language, params(row.getParams()));
            UserPublicProfile actor = row.getActorId() == null ? null : actors.get(row.getActorId());
            items.add(new NotificationView(
                    row.getId(), row.getType(), row.getTemplateKey(), text.title(), text.body(), text.actionLabel(),
                    template.icon(), text.deepLink(),
                    actor == null ? null : new NotificationView.Actor(actor.id(), actor.displayName()),
                    row.getCreatedAt(), row.getReadAt() != null));
        }
        NotificationSummary summary = summary(userId);
        return new NotificationPage(items, page.nextCursor(), summary.unreadCount(), summary.showBadgeOn());
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSummary summary(UUID userId) {
        long unread = 0;
        Set<BadgeTarget> places = EnumSet.noneOf(BadgeTarget.class);
        for (PullNotificationRepository.BadgeGroup group : notifications.unreadBadgeGroups(userId, clock.instant())) {
            unread += group.getCount();
            Set<BadgeTarget> targets = TemplateCatalog.parseTargets(group.getBadgeTargets());
            targets.removeAll(TemplateCatalog.parseTargets(group.getClearedBadges()));
            places.addAll(targets);
        }
        if (unread > 0) places.add(BadgeTarget.BELL);
        return new NotificationSummary(unread, List.copyOf(places));
    }

    @Override
    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        notifications.markRead(userId, notificationId, clock.instant());
    }

    @Override
    @Transactional
    public void markAllRead(UUID userId) {
        notifications.markAllRead(userId, clock.instant());
    }

    @Override
    @Transactional
    public void clearBadge(UUID userId, BadgeTarget target) {
        if (target == null || target == BadgeTarget.BELL) throw new PullNotificationErrors.InvalidBadgeTargetException();
        notifications.clearBadge(userId, target.name());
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
