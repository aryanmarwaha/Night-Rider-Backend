package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import in.theriders.ride.core.service.RideLifecycleService;
import in.theriders.ride.core.service.RideParticipantService;
import in.theriders.user.api.event.UserDeactivatedEvent;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * When an account is deleted: cancel the rides it organizes that haven't started, and leave the upcoming rides it
 * joined or requested. Each ride is its own transaction (through the services), so one failure doesn't stop the rest.
 */
@Component
class RideAccountCleanup {

    private static final Logger log = LoggerFactory.getLogger(RideAccountCleanup.class);

    private final RideParticipantRepository participants;
    private final RideLifecycleService lifecycle;
    private final RideParticipantService participation;

    RideAccountCleanup(RideParticipantRepository participants, RideLifecycleService lifecycle,
                       RideParticipantService participation) {
        this.participants = participants;
        this.lifecycle = lifecycle;
        this.participation = participation;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onUserDeactivated(UserDeactivatedEvent event) {
        UUID userId = event.userId();
        List<UUID> organized = participants.findRideIds(userId, ParticipantRole.ORGANIZER,
                List.of(ParticipantStatus.JOINED), List.of(RideStatus.SCHEDULED));
        for (UUID rideId : organized) {
            try {
                lifecycle.cancel(userId, rideId);
            } catch (RuntimeException ex) {
                log.warn("rides.cleanup_cancel_failed rideId={} reason={}", rideId, ex.getClass().getSimpleName());
            }
        }
        List<UUID> joined = participants.findRideIds(userId, ParticipantRole.RIDER,
                List.of(ParticipantStatus.JOINED, ParticipantStatus.PENDING),
                List.of(RideStatus.SCHEDULED, RideStatus.ONGOING));
        for (UUID rideId : joined) {
            try {
                participation.leave(userId, rideId);
            } catch (RuntimeException ex) {
                log.warn("rides.cleanup_leave_failed rideId={} reason={}", rideId, ex.getClass().getSimpleName());
            }
        }
        log.info("rides.account_cleanup userId={} cancelled={} left={}", userId, organized.size(), joined.size());
    }
}
