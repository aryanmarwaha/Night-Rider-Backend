package in.theriders.ride.core.service;

import in.theriders.ride.core.model.RideView;
import java.util.UUID;

/** Organizer-driven state changes: SCHEDULED → ONGOING → COMPLETED, SCHEDULED → CANCELLED. */
public interface RideLifecycleService {

    /** Allowed from {@code startsAt − theriders.rides.start-window}. */
    RideView start(UUID userId, UUID rideId);

    RideView complete(UUID userId, UUID rideId);

    RideView cancel(UUID userId, UUID rideId);
}
