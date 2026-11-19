package in.theriders.ride.core.persistence.repository;

import java.time.Instant;
import java.util.UUID;

/** Native-query projection: a rider who shared a ride with the viewer, and the most recent such ride. */
public interface CoRiderRow {

    UUID getUserId();

    UUID getRideId();

    String getRideTitle();

    Instant getStartsAt();

    String getRideStatus();
}
