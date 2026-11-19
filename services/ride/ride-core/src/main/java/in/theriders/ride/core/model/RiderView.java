package in.theriders.ride.core.model;

import java.util.UUID;

/** A rider's public identity on cards (organizer, avatar stack). Clients derive initials from {@code displayName}. */
public record RiderView(UUID userId, String displayName) {
}
