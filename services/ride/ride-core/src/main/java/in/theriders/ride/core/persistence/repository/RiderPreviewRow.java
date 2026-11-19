package in.theriders.ride.core.persistence.repository;

import java.util.UUID;

/** Native-query projection: one of the first JOINED riders of a ride. */
public interface RiderPreviewRow {

    UUID getRideId();

    UUID getUserId();
}
