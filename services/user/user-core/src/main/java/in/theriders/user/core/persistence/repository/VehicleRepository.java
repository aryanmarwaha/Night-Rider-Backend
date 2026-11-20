package in.theriders.user.core.persistence.repository;

import in.theriders.user.core.persistence.entity.VehicleEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRepository extends JpaRepository<VehicleEntity, UUID> {

    /** Primary first, then oldest first. */
    List<VehicleEntity> findByUserIdOrderByPrimaryDescCreatedAtAsc(UUID userId);

    Optional<VehicleEntity> findByIdAndUserId(UUID id, UUID userId);

    Optional<VehicleEntity> findFirstByUserIdAndPrimaryTrue(UUID userId);

    long countByUserId(UUID userId);
}
