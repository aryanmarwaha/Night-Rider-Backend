package in.theriders.ratingsandreview.core.service.impl;

import in.theriders.ratingsandreview.core.persistence.repository.AppFeedbackRepository;
import in.theriders.user.api.event.UserDeactivatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** A deleted account takes its rating and reports with it. */
@Component
class FeedbackAccountCleanup {

    private static final Logger log = LoggerFactory.getLogger(FeedbackAccountCleanup.class);

    private final AppFeedbackRepository feedback;

    FeedbackAccountCleanup(AppFeedbackRepository feedback) {
        this.feedback = feedback;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void onDeactivated(UserDeactivatedEvent event) {
        int removed = feedback.deleteAllForUser(event.userId());
        log.info("feedback.account_cleanup userId={} removed={}", event.userId(), removed);
    }
}
