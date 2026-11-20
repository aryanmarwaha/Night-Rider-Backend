package in.theriders.pullnotification.core.service.impl;

import in.theriders.pullnotification.api.model.BadgeTarget;
import in.theriders.pullnotification.api.model.PullNotificationType;
import in.theriders.pullnotification.core.persistence.entity.NotificationTemplateEntity;
import in.theriders.pullnotification.core.persistence.entity.NotificationTemplateTextEntity;
import in.theriders.pullnotification.core.persistence.repository.NotificationTemplateRepository;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Upserts the templates in {@code notifications/templates.json} on start-up (the JSON is the source of truth) and
 * loads them into {@link TemplateCatalog}. Templates missing from the file are deactivated, never deleted, so old
 * notifications still render.
 */
@Component
class TemplateSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TemplateSeeder.class);
    private static final String RESOURCE = "notifications/templates.json";

    record SeedText(String title, String body, String actionLabel) {
    }

    record SeedTemplate(String key, PullNotificationType type, String icon, String deepLink,
                        List<BadgeTarget> badgeTargets, boolean alsoPush, Integer ttlDays, Map<String, SeedText> texts) {
    }

    private final NotificationTemplateRepository templates;
    private final TemplateCatalog catalog;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactions;

    TemplateSeeder(NotificationTemplateRepository templates, TemplateCatalog catalog, ObjectMapper objectMapper,
                   TransactionTemplate transactions) {
        this.templates = templates;
        this.catalog = catalog;
        this.objectMapper = objectMapper;
        this.transactions = transactions;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        List<SeedTemplate> seeds;
        try (InputStream in = new ClassPathResource(RESOURCE).getInputStream()) {
            seeds = objectMapper.readValue(in, new TypeReference<List<SeedTemplate>>() {
            });
        }
        transactions.executeWithoutResult(status -> upsert(seeds));
        catalog.reload();
        log.info("pull_notifications.templates_seeded count={}", seeds.size());
    }

    private void upsert(List<SeedTemplate> seeds) {
        Set<String> keys = new HashSet<>();
        for (SeedTemplate seed : seeds) {
            keys.add(seed.key());
            NotificationTemplateEntity template = templates.findByTemplateKey(seed.key()).orElseGet(() -> {
                NotificationTemplateEntity created = new NotificationTemplateEntity();
                created.setTemplateKey(seed.key());
                return created;
            });
            template.setType(seed.type() == null ? PullNotificationType.GENERIC : seed.type());
            template.setIcon(seed.icon() == null ? "BELL" : seed.icon());
            template.setDeepLink(seed.deepLink());
            Set<BadgeTarget> targets = EnumSet.noneOf(BadgeTarget.class);
            if (seed.badgeTargets() != null) targets.addAll(seed.badgeTargets());
            targets.remove(BadgeTarget.BELL);
            template.setBadgeTargets(TemplateCatalog.joinTargets(targets));
            template.setAlsoPush(seed.alsoPush());
            template.setTtlDays(seed.ttlDays() == null || seed.ttlDays() <= 0 ? 90 : seed.ttlDays());
            template.setActive(true);
            Map<String, SeedText> texts = seed.texts() == null ? Map.of() : seed.texts();
            template.getTexts().removeIf(text -> !texts.containsKey(text.getLocale()));
            texts.forEach((rawLocale, seedText) -> {
                String locale = rawLocale.toLowerCase(Locale.ROOT);
                NotificationTemplateTextEntity text = template.getTexts().stream()
                        .filter(existing -> existing.getLocale().equals(locale))
                        .findFirst()
                        .orElseGet(() -> {
                            NotificationTemplateTextEntity created = new NotificationTemplateTextEntity();
                            created.setTemplate(template);
                            created.setLocale(locale);
                            template.getTexts().add(created);
                            return created;
                        });
                text.setTitle(seedText.title());
                text.setBody(seedText.body());
                text.setActionLabel(seedText.actionLabel());
            });
            templates.save(template);
        }
        templates.findAll().stream()
                .filter(template -> !keys.contains(template.getTemplateKey()) && template.isActive())
                .forEach(template -> template.setActive(false));
    }
}
