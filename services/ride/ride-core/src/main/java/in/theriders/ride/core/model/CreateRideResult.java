package in.theriders.ride.core.model;

/** {@code created} is false when an earlier request with the same idempotency key already created {@code ride}. */
public record CreateRideResult(RideView ride, boolean created) {
}
