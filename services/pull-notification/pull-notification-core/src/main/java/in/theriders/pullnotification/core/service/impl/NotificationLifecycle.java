package in.theriders.pullnotification.core.service.impl;

import in.theriders.pullnotification.api.model.PullNotificationTemplates;
import in.theriders.pullnotification.api.service.PullNotificationService;
import in.theriders.pullnotification.core.persistence.repository.PullNotificationRepository;
import in.theriders.user.api.event.UserDeactivatedEvent;
import in.theriders.user.api.event.UserRegisteredEvent;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/** Welcome on registration, clean-up on account deletion, and the daily purge of expired notifications. */
@Component
class NotificationLifecycle {

    private static final Logger log = LoggerFactory.getLogger(NotificationLifecycle.class);
    private static final int DELETE_BATCH = 1000;
    private static final int MAX_BATCHES = 100;

    private final PullNotificationService pullNotifications;
    private final PullNotificationRepository notifications;
    private final TransactionTemplate transactions;
    private final Clock clock;

    NotificationLifecycle(PullNotificationService pullNotifications, PullNotificationRepository notifications,
                          TransactionTemplate transactions, Clock clock) {
        this.pullNotifications = pullNotifications;
        this.notifications = notifications;
        this.transactions = transactions;
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void onRegistered(UserRegisteredEvent event) {
        try {
            pullNotifications.notify(List.of(event.userId()), PullNotificationTemplates.GENERIC_WELCOME, Map.of(),
                    null, PullNotificationTemplates.GENERIC_WELCOME);
        } catch (RuntimeException ex) {
            log.warn("pull_notifications.welcome_failed reason={}", ex.getClass().getSimpleName());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void onDeactivated(UserDeactivatedEvent event) {
        int removed = notifications.deleteAllForRecipient(event.userId());
        log.info("pull_notifications.account_cleanup userId={} removed={}", event.userId(), removed);
    }

    @Scheduled(cron = "${theriders.pull-notifications.cleanup-cron:0 30 3 * * *}")
    void purgeExpired() {
        int total = 0;
        for (int i = 0; i < MAX_BATCHES; i++) {
            Integer removed = transactions.execute(status -> notifications.deleteExpired(clock.instant(), DELETE_BATCH));
            if (removed == null || removed == 0) break;
            total += removed;
        }
        if (total > 0) log.info("pull_notifications.expired_deleted count={}", total);
    }
}
