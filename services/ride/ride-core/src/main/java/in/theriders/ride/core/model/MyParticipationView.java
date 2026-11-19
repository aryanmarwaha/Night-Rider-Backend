package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import java.time.Instant;

/** The caller's own participation in a ride (null in a RideView if they never joined or requested). */
public record MyParticipationView(ParticipantRole role, ParticipantStatus status, Instant joinedAt) {
}
