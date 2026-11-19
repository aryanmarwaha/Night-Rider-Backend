package in.theriders.ride.core.service;

import in.theriders.platform.common.CursorPage;
import in.theriders.ride.core.model.ParticipantView;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import java.util.UUID;

/**
 * Joining and managing riders. Join, approve and reject work while the ride is SCHEDULED or ONGOING.
 * When the ride has a linked conversation, chat membership follows (see {@code RideConversationSync}).
 */
public interface RideParticipantService {

    /** OPEN rides: JOINED immediately. APPROVAL_REQUIRED: PENDING until the organizer approves. Idempotent. */
    RideView join(UUID userId, UUID rideId);

    RideView leave(UUID userId, UUID rideId);

    CursorPage<ParticipantView> list(UUID userId, UUID rideId, ParticipantStatus status, String cursor, Integer limit);

    ParticipantView approve(UUID userId, UUID rideId, UUID participantUserId);

    ParticipantView reject(UUID userId, UUID rideId, UUID participantUserId);

    void remove(UUID userId, UUID rideId, UUID participantUserId);
}
