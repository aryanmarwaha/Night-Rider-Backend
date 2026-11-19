package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import java.time.Instant;
import java.util.UUID;

public record ParticipantView(UUID userId, String displayName, ParticipantRole role, ParticipantStatus status,
                              Instant requestedAt, Instant joinedAt) {
}
