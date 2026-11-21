package in.theriders.ride.core.service.impl;

import in.theriders.media.api.service.MediaStorageService;
import in.theriders.ride.core.model.CoverImageView;
import in.theriders.ride.core.model.MyParticipationView;
import in.theriders.ride.core.model.RideImageView;
import in.theriders.ride.core.model.RideRouteView;
import in.theriders.ride.core.model.RideSummaryView;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.model.RiderView;
import in.theriders.ride.core.model.WaypointView;
import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideImageEntity;
import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import in.theriders.ride.core.persistence.entity.RideWaypointEntity;
import in.theriders.ride.core.persistence.entity.WaypointKind;
import in.theriders.ride.core.persistence.repository.RideBookmarkRepository;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import in.theriders.ride.core.persistence.repository.RiderPreviewRow;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Builds ride views for one viewer (null = guest). Everything that varies per ride is loaded in batches per page:
 * the viewer's participations and bookmarks, the first riders of each ride and all needed display names.
 */
@Component
class RideViewMapper {

    static final int RIDERS_PREVIEW_SIZE = 3;

    private final RideParticipantRepository participants;
    private final RideBookmarkRepository bookmarks;
    private final UserLookupService users;
    private final MediaStorageService media;

    RideViewMapper(RideParticipantRepository participants, RideBookmarkRepository bookmarks,
                   UserLookupService users, MediaStorageService media) {
        this.participants = participants;
        this.bookmarks = bookmarks;
        this.users = users;
        this.media = media;
    }

    // ---------------------------------------------------------------- full view (detail and mutations)

    RideView toView(RideEntity ride, UUID viewerId) {
        PageContext context = load(List.of(ride), viewerId);
        RideParticipantEntity me = context.mine.get(ride.getId());
        boolean member = me != null && (me.getRole() == ParticipantRole.ORGANIZER || me.isJoined());
        List<RideImageView> images = ride.getImages().stream()
                .map(image -> new RideImageView(image.getId(), image.getMediaKey(), media.readUrl(image.getMediaKey()),
                        image.getWidth(), image.getHeight(), image.getPosition()))
                .toList();
        RideRouteView route = new RideRouteView(
                ride.getRoute().getEncodedPolyline(),
                ride.getRoute().getDistanceMeters(),
                ride.getRoute().getDurationSeconds(),
                ride.getWaypoints().stream()
                        .map(w -> new WaypointView(w.getPosition(), w.getKind(), w.getLat(), w.getLng(), w.getName(), w.getPlaceId()))
                        .toList());
        return new RideView(
                ride.getId(),
                ride.getOrganizerId(),
                context.displayName(ride.getOrganizerId()),
                ride.getTitle(),
                ride.getDescription(),
                ride.getVehicleType(),
                ride.getDifficulty(),
                ride.getVisibility(),
                ride.getJoinPolicy(),
                ride.getStatus(),
                ride.getStartsAt(),
                ride.getTimeZone(),
                ride.getEstimatedDurationMinutes(),
                ride.getStartedAt(),
                ride.getCompletedAt(),
                ride.getCancelledAt(),
                ride.getMaxParticipants(),
                ride.getParticipantCount(),
                spotsLeft(ride),
                context.preview(ride.getId()),
                context.bookmarked.contains(ride.getId()),
                route,
                images,
                images.isEmpty() ? null : images.getFirst().url(),
                member ? ride.getConversationId() : null,
                me == null ? null : new MyParticipationView(me.getRole(), me.getStatus(), me.getJoinedAt()),
                null,
                ride.getCreatedAt(),
                ride.getUpdatedAt());
    }

    // ---------------------------------------------------------------- summaries (lists and cards)

    /** {@code nearLat}/{@code nearLng} (nullable) add {@code distanceKm}. */
    List<RideSummaryView> toSummaries(Collection<RideEntity> rides, UUID viewerId, Double nearLat, Double nearLng) {
        if (rides.isEmpty()) return List.of();
        PageContext context = load(rides, viewerId);
        return rides.stream().map(ride -> toSummary(ride, context, nearLat, nearLng)).toList();
    }

    private RideSummaryView toSummary(RideEntity ride, PageContext context, Double nearLat, Double nearLng) {
        RideImageEntity cover = ride.getImages().isEmpty() ? null : ride.getImages().getFirst();
        RideParticipantEntity me = context.mine.get(ride.getId());
        Integer durationMinutes = ride.getEstimatedDurationMinutes() != null ? ride.getEstimatedDurationMinutes()
                : ride.getRoute().getDurationSeconds() == null ? null
                : (int) Math.round(ride.getRoute().getDurationSeconds() / 60.0);
        Double distanceKm = nearLat == null || nearLng == null ? null
                : Math.round(Geo.distanceMeters(nearLat, nearLng, ride.getRoute().getStartLat(), ride.getRoute().getStartLng()) / 100.0) / 10.0;
        return new RideSummaryView(
                ride.getId(),
                ride.getTitle(),
                ride.getStatus(),
                ride.getVehicleType(),
                ride.getDifficulty(),
                ride.getVisibility(),
                ride.getJoinPolicy(),
                ride.getStartsAt(),
                ride.getTimeZone(),
                waypointName(ride, WaypointKind.START),
                waypointName(ride, WaypointKind.END),
                ride.getRoute().getDistanceMeters(),
                durationMinutes,
                cover == null ? null
                        : new CoverImageView(cover.getMediaKey(), media.readUrl(cover.getMediaKey()), cover.getWidth(), cover.getHeight()),
                new RiderView(ride.getOrganizerId(), context.displayName(ride.getOrganizerId())),
                ride.getParticipantCount(),
                ride.getMaxParticipants(),
                spotsLeft(ride),
                context.preview(ride.getId()),
                context.bookmarked.contains(ride.getId()),
                me == null ? null : me.getStatus(),
                distanceKm,
                ride.getStartedAt(),
                me != null && me.getStatus() == ParticipantStatus.JOINED ? ride.getConversationId() : null);
    }

    // ---------------------------------------------------------------- batch loading

    /** Per-page lookups. Guests ({@code viewerId == null}) skip the viewer-specific queries. */
    private PageContext load(Collection<RideEntity> rides, UUID viewerId) {
        List<UUID> rideIds = rides.stream().map(RideEntity::getId).toList();

        Map<UUID, RideParticipantEntity> mine = viewerId == null ? Map.of()
                : participants.findForUser(viewerId, rideIds).stream()
                        .collect(Collectors.toMap(p -> p.getRide().getId(), Function.identity()));
        Set<UUID> bookmarked = viewerId == null ? Set.of() : new HashSet<>(bookmarks.findBookmarkedRideIds(viewerId, rideIds));

        Map<UUID, List<UUID>> previewIds = new LinkedHashMap<>();
        for (RiderPreviewRow row : participants.findRiderPreviews(rideIds, RIDERS_PREVIEW_SIZE)) {
            previewIds.computeIfAbsent(row.getRideId(), id -> new ArrayList<>()).add(row.getUserId());
        }

        Set<UUID> userIds = new HashSet<>();
        rides.forEach(ride -> userIds.add(ride.getOrganizerId()));
        previewIds.values().forEach(userIds::addAll);
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(userIds);

        return new PageContext(mine, bookmarked, previewIds, profiles);
    }

    private record PageContext(
            Map<UUID, RideParticipantEntity> mine,
            Set<UUID> bookmarked,
            Map<UUID, List<UUID>> previewIds,
            Map<UUID, UserPublicProfile> profiles) {

        String displayName(UUID userId) {
            UserPublicProfile profile = profiles.get(userId);
            return profile == null ? null : profile.displayName();
        }

        /** Deactivated users are left out of the preview. */
        List<RiderView> preview(UUID rideId) {
            return previewIds.getOrDefault(rideId, List.of()).stream()
                    .filter(profiles::containsKey)
                    .map(userId -> new RiderView(userId, displayName(userId)))
                    .toList();
        }
    }

    private static Integer spotsLeft(RideEntity ride) {
        return ride.getMaxParticipants() == null ? null : Math.max(0, ride.getMaxParticipants() - ride.getParticipantCount());
    }

    private static String waypointName(RideEntity ride, WaypointKind kind) {
        return ride.getWaypoints().stream()
                .filter(waypoint -> waypoint.getKind() == kind)
                .map(RideWaypointEntity::getName)
                .findFirst()
                .orElse(null);
    }
}
