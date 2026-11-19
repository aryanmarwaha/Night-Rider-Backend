package in.theriders.chat.api.spi;

import java.time.Instant;
import java.util.UUID;

/**
 * Live ride details shown on RIDE and SYSTEM messages. Supplied by a {@link RideReferenceResolver}; chat never stores
 * them. Enum-like fields are strings so this module doesn't depend on the ride service's types.
 *
 * @param coverImageUrl    nullable presigned URL
 * @param maxParticipants  null = unlimited
 */
public record RideReference(
        UUID id,
        String title,
        Instant startsAt,
        String status,
        String vehicleType,
        String coverImageUrl,
        int participantCount,
        Integer maxParticipants) {
}
