package in.theriders.ride.core.persistence.repository;

import in.theriders.ride.core.persistence.entity.RideEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Dynamic searches (discovery, "my rides") live in {@code RideQueries}. */
public interface RideRepository extends JpaRepository<RideEntity, UUID> {

    Optional<RideEntity> findByOrganizerIdAndClientRequestId(UUID organizerId, String clientRequestId);
}
