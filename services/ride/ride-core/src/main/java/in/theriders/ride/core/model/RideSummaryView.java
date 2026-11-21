package in.theriders.ride.core.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Lightweight ride for lists and cards (discovery, my rides, bookmarks): no polyline or waypoint list.
 * Open {@code GET /rides/{id}} for the full {@link RideView}.
 *
 * @param startName              START waypoint name (nullable)
 * @param endName                END waypoint name (nullable)
 * @param durationMinutes        organizer's estimate, else the route's driving time (nullable)
 * @param spotsLeft              null = unlimited
 * @param ridersPreview          first 3 JOINED riders (organizer usually first)
 * @param isBookmarked           always false for guests
 * @param myParticipationStatus  the caller's status, or null
 * @param distanceKm             from the {@code near} point of a search, else null
 * @param startedAt              when the organizer started it (ONGOING / COMPLETED), else null
 * @param conversationId         the ride's crew chat, only for a caller who has JOINED (or organizes) it
 */
public record RideSummaryView(
        UUID id,
        String title,
        RideStatus status,
        VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        Instant startsAt,
        String timeZone,
        String startName,
        String endName,
        Integer distanceMeters,
        Integer durationMinutes,
        CoverImageView coverImage,
        RiderView organizer,
        int participantCount,
        Integer maxParticipants,
        Integer spotsLeft,
        List<RiderView> ridersPreview,
        @JsonProperty("isBookmarked") boolean isBookmarked,
        ParticipantStatus myParticipationStatus,
        Double distanceKm,
        Instant startedAt,
        UUID conversationId) {
}
