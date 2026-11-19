package in.theriders.ride.core.service.impl;

import in.theriders.chat.api.spi.RideReference;
import in.theriders.chat.api.spi.RideReferenceResolver;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.repository.RideRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Supplies live ride details to the chat service (implements its SPI, so chat never depends on this module).
 * Rides are readable by anyone who has the id (PRIVATE only hides them from discovery), so every existing ride is
 * visible; CANCELLED/COMPLETED rides are returned with their status.
 */
@Service
public class RideReferenceResolverImpl implements RideReferenceResolver {

    private final RideRepository rides;
    private final MediaStorageService media;

    public RideReferenceResolverImpl(RideRepository rides, MediaStorageService media) {
        this.rides = rides;
        this.media = media;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, RideReference> resolveAll(Collection<UUID> rideIds, UUID viewerId) {
        if (rideIds.isEmpty()) return Map.of();
        return rides.findAllById(new HashSet<>(rideIds)).stream()
                .map(this::toReference)
                .collect(Collectors.toUnmodifiableMap(RideReference::id, Function.identity()));
    }

    private RideReference toReference(RideEntity ride) {
        return new RideReference(
                ride.getId(),
                ride.getTitle(),
                ride.getStartsAt(),
                ride.getStatus().name(),
                ride.getVehicleType().name(),
                media.readUrl(ride.coverImageKey()),
                ride.getParticipantCount(),
                ride.getMaxParticipants());
    }
}
