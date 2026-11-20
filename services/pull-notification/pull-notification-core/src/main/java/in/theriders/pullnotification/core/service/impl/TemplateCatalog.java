package in.theriders.pullnotification.core.service.impl;

import in.theriders.pullnotification.api.model.BadgeTarget;
import in.theriders.pullnotification.api.model.PullNotificationType;
import in.theriders.pullnotification.core.config.PullNotificationProperties;
import in.theriders.pullnotification.core.persistence.entity.NotificationTemplateEntity;
import in.theriders.pullnotification.core.persistence.entity.NotificationTemplateTextEntity;
import in.theriders.pullnotification.core.persistence.repository.NotificationTemplateRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * In-memory copy of all templates (a handful of rows), reloaded by the seeder. Renders {placeholders} from params;
 * unknown placeholders render empty, values are inserted as plain text.
 */
@Component
class TemplateCatalog {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z0-9_]+)}");

    record Text(String title, String body, String actionLabel) {
    }

    record Template(UUID id, String key, PullNotificationType type, String icon, String deepLink,
                    Set<BadgeTarget> badgeTargets, boolean alsoPush, int ttlDays, boolean active,
                    Map<String, Text> texts) {
    }

    record Rendered(String title, String body, String actionLabel, String deepLink) {
    }

    private final NotificationTemplateRepository templates;
    private final PullNotificationProperties properties;
    private volatile Map<UUID, Template> byId = Map.of();
    private volatile Map<String, Template> byKey = Map.of();

    TemplateCatalog(NotificationTemplateRepository templates, PullNotificationProperties properties) {
        this.templates = templates;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public void reload() {
        List<Template> all = templates.findAll().stream().map(TemplateCatalog::toTemplate).toList();
        byId = all.stream().collect(Collectors.toUnmodifiableMap(Template::id, t -> t));
        byKey = all.stream().collect(Collectors.toUnmodifiableMap(Template::key, t -> t));
    }

    Template byKey(String key) {
        return byKey.get(key);
    }

    Template byId(UUID id) {
        return byId.get(id);
    }

    /** Text in {@code language}, else the default locale, else any. */
    Rendered render(Template template, String language, Map<String, String> params) {
        Text text = template.texts().get(language);
        if (text == null) text = template.texts().get(properties.defaultLocale());
        if (text == null) text = template.texts().values().stream().findFirst().orElse(new Text("", "", null));
        return new Rendered(
                fill(text.title(), params),
                fill(text.body(), params),
                blankToNull(fill(text.actionLabel(), params)),
                blankToNull(fill(template.deepLink(), params)));
    }

    static String language(Locale locale) {
        return locale == null || locale.getLanguage().isBlank() ? "" : locale.getLanguage().toLowerCase(Locale.ROOT);
    }

    static Set<BadgeTarget> parseTargets(String csv) {
        Set<BadgeTarget> result = EnumSet.noneOf(BadgeTarget.class);
        if (csv == null || csv.isBlank()) return result;
        for (String part : csv.split(",")) {
            String name = part.strip();
            if (name.isEmpty()) continue;
            try {
                result.add(BadgeTarget.valueOf(name));
            } catch (IllegalArgumentException ignored) {
                // A target removed from the enum: ignore old rows.
            }
        }
        return result;
    }

    static String joinTargets(Set<BadgeTarget> targets) {
        return targets.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
    }

    private static String fill(String pattern, Map<String, String> params) {
        if (pattern == null) return null;
        Matcher matcher = PLACEHOLDER.matcher(pattern);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = params == null ? null : params.get(matcher.group(1));
            matcher.appendReplacement(out, Matcher.quoteReplacement(value == null ? "" : value));
        }
        matcher.appendTail(out);
        return out.toString().strip();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static Template toTemplate(NotificationTemplateEntity entity) {
        Map<String, Text> texts = new ConcurrentHashMap<>();
        for (NotificationTemplateTextEntity text : entity.getTexts()) {
            texts.put(text.getLocale(), new Text(text.getTitle(), text.getBody(), text.getActionLabel()));
        }
        Set<BadgeTarget> targets = parseTargets(entity.getBadgeTargets());
        targets.remove(BadgeTarget.BELL);
        return new Template(entity.getId(), entity.getTemplateKey(), entity.getType(), entity.getIcon(),
                entity.getDeepLink(), targets, entity.isAlsoPush(), entity.getTtlDays(), entity.isActive(),
                Map.copyOf(texts));
    }
}
