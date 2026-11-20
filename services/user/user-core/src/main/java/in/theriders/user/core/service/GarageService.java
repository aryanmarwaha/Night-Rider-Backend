package in.theriders.user.core.service;

import in.theriders.user.core.model.VehicleCommand;
import in.theriders.user.core.persistence.entity.VehicleEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A rider's bikes. Exactly one bike is primary whenever the garage is not empty. */
public interface GarageService {

    List<VehicleEntity> list(UUID userId);

    Optional<VehicleEntity> primary(UUID userId);

    VehicleEntity add(UUID userId, VehicleCommand command);

    VehicleEntity update(UUID userId, UUID vehicleId, VehicleCommand command);

    /** Removing the primary bike promotes the oldest remaining one. */
    void remove(UUID userId, UUID vehicleId);
}
