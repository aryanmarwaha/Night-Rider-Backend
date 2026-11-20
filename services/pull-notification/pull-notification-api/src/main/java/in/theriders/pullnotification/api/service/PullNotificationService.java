package in.theriders.pullnotification.api.service;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Public API of the pull-notification service: creates in-app notifications (the feed behind the bell). Every in-app
 * notification goes through here; the text comes from the template, filled with {@code params}.
 */
public interface PullNotificationService {

    /**
     * Creates one notification per recipient from the active template {@code templateKey}. Joins the caller's
     * transaction, so a rolled-back action leaves no notification. A notification whose {@code (recipient, dedupeKey)}
     * already exists is skipped (null {@code dedupeKey} = never deduplicated).
     *
     * @param params   values for the template's {placeholders}; plain text, never HTML
     * @param actorId  the rider who caused it, or null (system)
     * @throws IllegalArgumentException if the template is unknown or inactive
     */
    void notify(Collection<UUID> recipientIds, String templateKey, Map<String, String> params, UUID actorId,
                String dedupeKey);
}
