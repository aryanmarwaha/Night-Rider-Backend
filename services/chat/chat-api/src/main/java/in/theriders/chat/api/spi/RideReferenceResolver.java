package in.theriders.chat.api.spi;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * SPI: chat asks the ride owner for live ride details instead of copying them into messages. Implemented by the
 * ride service (dependency inversion keeps chat free of any ride dependency). In a microservice split the
 * implementation becomes an HTTP client of the ride service.
 * <p>
 * If no implementation is present, RIDE messages can't be sent and rides render as {@code null}.
 */
public interface RideReferenceResolver {

    /**
     * Rides the viewer may see, keyed by ride id. Unknown or hidden rides are simply absent.
     */
    Map<UUID, RideReference> resolveAll(Collection<UUID> rideIds, UUID viewerId);

    default Optional<RideReference> resolve(UUID rideId, UUID viewerId) {
        return Optional.ofNullable(resolveAll(java.util.List.of(rideId), viewerId).get(rideId));
    }
}
