package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.core.persistence.repository.NotificationPreferenceRepository;
import in.theriders.pushnotification.core.persistence.repository.UserDeviceRepository;
import in.theriders.user.api.event.UserDeactivatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** A deleted account gets no more pushes: forget its devices and settings. */
@Component
class NotificationAccountCleanup {

    private static final Logger log = LoggerFactory.getLogger(NotificationAccountCleanup.class);

    private final UserDeviceRepository devices;
    private final NotificationPreferenceRepository preferences;

    NotificationAccountCleanup(UserDeviceRepository devices, NotificationPreferenceRepository preferences) {
        this.devices = devices;
        this.preferences = preferences;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void onUserDeactivated(UserDeactivatedEvent event) {
        int removed = devices.deleteAllForUser(event.userId());
        preferences.deleteById(event.userId());
        log.info("push.account_cleanup userId={} devices={}", event.userId(), removed);
    }
}
