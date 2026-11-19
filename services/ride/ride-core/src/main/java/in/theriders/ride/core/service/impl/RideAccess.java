package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.repository.RideRepository;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Lookup, organizer and state checks shared by the ride services. */
@Component
class RideAccess {

    private final RideRepository rides;

    RideAccess(RideRepository rides) {
        this.rides = rides;
    }

    RideEntity requireRide(UUID rideId) {
        return rides.findById(rideId).orElseThrow(RideErrors.RideNotFoundException::new);
    }

    RideEntity requireOrganizedBy(UUID rideId, UUID userId) {
        RideEntity ride = requireRide(rideId);
        if (!ride.getOrganizerId().equals(userId)) throw new RideErrors.NotRideOrganizerException();
        return ride;
    }

    static void requireStatus(RideEntity ride, RideStatus... allowed) {
        if (Arrays.stream(allowed).noneMatch(status -> status == ride.getStatus())) {
            throw new RideErrors.RideInvalidStateException("Not possible while the ride is " + ride.getStatus() + ".");
        }
    }
}
