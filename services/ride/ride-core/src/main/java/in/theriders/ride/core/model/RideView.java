package in.theriders.ride.core.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.VehicleType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A ride as seen by one user.
 *
 * @param spotsLeft         null = unlimited
 * @param ridersPreview     first 3 JOINED riders
 * @param isBookmarked      always false for guests
 * @param conversationId    only shown to the organizer and JOINED riders
 * @param myParticipation   the caller's participation, or null (always null for guests)
 * @param distanceKm        straight-line distance from the {@code near} point of a search, else null
 */
public record RideView(
        UUID id,
        UUID organizerId,
        String organizerDisplayName,
        String title,
        String description,
        VehicleType vehicleType,
        RideDifficulty difficulty,
        RideVisibility visibility,
        JoinPolicy joinPolicy,
        RideStatus status,
        Instant startsAt,
        String timeZone,
        Integer estimatedDurationMinutes,
        Instant startedAt,
        Instant completedAt,
        Instant cancelledAt,
        Integer maxParticipants,
        int participantCount,
        Integer spotsLeft,
        List<RiderView> ridersPreview,
        @JsonProperty("isBookmarked") boolean isBookmarked,
        RideRouteView route,
        List<RideImageView> images,
        String coverImageUrl,
        UUID conversationId,
        MyParticipationView myParticipation,
        Double distanceKm,
        Instant createdAt,
        Instant updatedAt) {
}
