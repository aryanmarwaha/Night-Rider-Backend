package in.theriders.ride.core.model;

import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Discovery filters; all optional. {@code organizerId} narrows to one organizer's rides (for public profiles). Without {@code conversationId} only PUBLIC rides are returned and {@code status}
 * defaults to SCHEDULED. With {@code conversationId} (caller must be a member) all of that chat's rides are returned.
 *
 * @param q              words that must all appear in the title, description or a waypoint name (case-insensitive)
 * @param minKm          route distance at least this (km)
 * @param maxKm          route distance at most this (km)
 * @param minDurationMin duration (organizer's estimate, else the route's) at least this (minutes)
 * @param maxDurationMin duration at most this (minutes)
 * @param difficulties   any of these difficulties (empty = any)
 * @param hasSpots       only rides with no cap or a free spot
 */
public record RideSearchCriteria(
        Double nearLat,
        Double nearLng,
        Double radiusKm,
        Instant from,
        Instant to,
        VehicleType vehicleType,
        RideStatus status,
        UUID conversationId,
        UUID organizerId,
        String q,
        Integer minKm,
        Integer maxKm,
        Integer minDurationMin,
        Integer maxDurationMin,
        List<RideDifficulty> difficulties,
        Boolean hasSpots,
        String cursor,
        Integer limit) {
}
