package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.RideStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * A rider the viewer has ridden (or will ride) with, for "add members" suggestions. {@code ride} is the most recent
 * shared ride; clients show "Rode {title} with you" for COMPLETED rides and "Going on {title}" otherwise.
 */
public record CoRiderView(UUID userId, String displayName, SharedRide ride) {

    public record SharedRide(UUID id, String title, Instant startsAt, RideStatus status) {
    }
}
