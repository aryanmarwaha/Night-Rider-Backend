package in.theriders.ride.core.service.impl;

import in.theriders.chat.api.service.ConversationMembershipService;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.StoredMedia;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.ride.core.config.RidesProperties;
import in.theriders.ride.core.model.CreateRideCommand;
import in.theriders.ride.core.model.CreateRideResult;
import in.theriders.ride.core.model.MyRidesRole;
import in.theriders.ride.core.model.MyRidesWhen;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.model.RideSearchCriteria;
import in.theriders.ride.core.model.RideSummaryView;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.model.RouteInput;
import in.theriders.ride.core.model.UpdateRideCommand;
import in.theriders.ride.core.model.WaypointInput;
import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideImageEntity;
import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import in.theriders.ride.core.persistence.entity.RideRoute;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.RideVisibility;
import in.theriders.ride.core.persistence.entity.RideWaypointEntity;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import in.theriders.ride.core.persistence.repository.RideRepository;
import in.theriders.ride.core.service.RideService;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideServiceImpl implements RideService {

    private static final Logger log = LoggerFactory.getLogger(RideServiceImpl.class);

    private final RideRepository rides;
    private final RideParticipantRepository participants;
    private final RideAccess access;
    private final RouteValidator routeValidator;
    private final RideViewMapper views;
    private final RideQueries queries;
    private final RideConversationSync conversationSync;
    private final ConversationMembershipService memberships;
    private final MediaStorageService media;
    private final RidesProperties properties;
    private final Clock clock;

    public RideServiceImpl(RideRepository rides,
                           RideParticipantRepository participants,
                           RideAccess access,
                           RouteValidator routeValidator,
                           RideViewMapper views,
                           RideQueries queries,
                           RideConversationSync conversationSync,
                           ConversationMembershipService memberships,
                           MediaStorageService media,
                           RidesProperties properties,
                           Clock clock) {
        this.rides = rides;
        this.participants = participants;
        this.access = access;
        this.routeValidator = routeValidator;
        this.views = views;
        this.queries = queries;
        this.conversationSync = conversationSync;
        this.memberships = memberships;
        this.media = media;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CreateRideResult create(UUID userId, String idempotencyKey, CreateRideCommand command) {
        String requestKey = normalizeIdempotencyKey(idempotencyKey);
        if (requestKey != null) {
            var existing = rides.findByOrganizerIdAndClientRequestId(userId, requestKey);
            if (existing.isPresent()) {
                log.info("rides.create.replayed rideId={}", existing.get().getId());
                return new CreateRideResult(views.toView(existing.get(), userId), false);
            }
        }
        Instant now = clock.instant();
        requireFuture(command.startsAt(), now);
        String timeZone = requireZone(command.timeZone());
        if (command.maxParticipants() != null && command.maxParticipants() < 2) {
            throw new RideErrors.InvalidRideException("maxParticipants must be at least 2.");
        }
        RideRoute route = routeValidator.validate(command.route());

        RideEntity ride = new RideEntity(
                TimeOrderedIds.newId(),
                userId,
                command.title().strip(),
                command.vehicleType(),
                command.visibility() != null ? command.visibility() : RideVisibility.PUBLIC,
                command.joinPolicy() != null ? command.joinPolicy() : JoinPolicy.OPEN,
                command.startsAt(),
                timeZone,
                route,
                now);
        ride.setDescription(blankToNull(command.description()));
        ride.setDifficulty(command.difficulty());
        ride.setEstimatedDurationMinutes(command.estimatedDurationMinutes());
        ride.setMaxParticipants(command.maxParticipants());
        ride.setClientRequestId(requestKey);
        setWaypoints(ride, command.route().waypoints());
        rides.save(ride);
        participants.save(new RideParticipantEntity(
                TimeOrderedIds.newId(), ride, userId, ParticipantRole.ORGANIZER, ParticipantStatus.JOINED, now));

        if (command.conversation() != null) conversationSync.link(ride, userId, command.conversation());
        log.info("rides.created rideId={}", ride.getId());
        return new CreateRideResult(views.toView(ride, userId), true);
    }

    private static String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank()) return null;
        String trimmed = key.strip();
        if (trimmed.length() > 64 || !trimmed.matches("[A-Za-z0-9_-]+")) {
            throw new RideErrors.InvalidRideException("Idempotency-Key must be 1-64 letters, digits, '-' or '_'.");
        }
        return trimmed;
    }

    @Override
    @Transactional(readOnly = true)
    public RideView get(UUID viewerId, UUID rideId) {
        return views.toView(access.requireRide(rideId), viewerId);
    }

    @Override
    @Transactional
    public RideView update(UUID userId, UUID rideId, UpdateRideCommand command) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        if (command.title() != null && !command.title().isBlank()) ride.setTitle(command.title().strip());
        if (command.description() != null) ride.setDescription(blankToNull(command.description()));
        if (command.vehicleType() != null) ride.setVehicleType(command.vehicleType());
        if (command.difficulty() != null) ride.setDifficulty(command.difficulty());
        if (command.visibility() != null) ride.setVisibility(command.visibility());
        if (command.joinPolicy() != null) ride.setJoinPolicy(command.joinPolicy());
        if (command.startsAt() != null) {
            requireFuture(command.startsAt(), clock.instant());
            ride.setStartsAt(command.startsAt());
        }
        if (command.timeZone() != null) ride.setTimeZone(requireZone(command.timeZone()));
        if (command.estimatedDurationMinutes() != null) ride.setEstimatedDurationMinutes(command.estimatedDurationMinutes());
        if (command.maxParticipants() != null) {
            int max = command.maxParticipants();
            if (max == 0) {
                ride.setMaxParticipants(null);
            } else if (max < 2 || max < ride.getParticipantCount()) {
                throw new RideErrors.InvalidRideException(
                        "maxParticipants must be at least 2 and not below the current participant count.");
            } else {
                ride.setMaxParticipants(max);
            }
        }
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView replaceRoute(UUID userId, UUID rideId, RouteInput route) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        ride.setRoute(routeValidator.validate(route));
        ride.getWaypoints().clear();
        rides.flush(); // delete the old waypoints before inserting the new ones
        setWaypoints(ride, route.waypoints());
        return views.toView(ride, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<RideSummaryView> search(UUID viewerId, RideSearchCriteria criteria) {
        int size = PageLimits.clamp(criteria.limit(), properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(criteria.cursor());

        boolean byConversation = criteria.conversationId() != null;
        if (byConversation) {
            if (viewerId == null) throw new RideErrors.LoginRequiredException();
            if (memberships.activeRole(criteria.conversationId(), viewerId).isEmpty()) {
                throw new RideErrors.ConversationNotFoundException();
            }
        }
        RideStatus status = criteria.status() != null ? criteria.status() : byConversation ? null : RideStatus.SCHEDULED;
        // Discovery of scheduled rides hides ones whose start already passed (never started), unless asked otherwise.
        Instant from = criteria.from() == null && status == RideStatus.SCHEDULED && !byConversation
                ? clock.instant()
                : criteria.from();
        RideQueries.Box box = box(criteria);

        List<RideEntity> rows = queries.discover(new RideQueries.DiscoveryFilter(
                criteria.conversationId(),
                criteria.organizerId(),
                !byConversation,
                status == null ? null : status.name(),
                box,
                from,
                criteria.to(),
                criteria.vehicleType() == null ? null : criteria.vehicleType().name()), after, size + 1);
        CursorPage<RideEntity> page = CursorPage.of(rows, size, ride -> new Cursor(ride.getStartsAt(), ride.getId()).encode());
        return new CursorPage<>(views.toSummaries(page.items(), viewerId, criteria.nearLat(), criteria.nearLng()), page.nextCursor());
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<RideSummaryView> mine(UUID userId, MyRidesRole role, MyRidesWhen when, String cursor, Integer limit) {
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(cursor);
        MyRidesRole effectiveRole = role != null ? role : MyRidesRole.RIDER;
        MyRidesWhen effectiveWhen = when != null ? when : MyRidesWhen.UPCOMING;

        List<String> participantStatuses = effectiveRole == MyRidesRole.ORGANIZER
                ? List.of(ParticipantStatus.JOINED.name())
                : List.of(ParticipantStatus.JOINED.name(), ParticipantStatus.PENDING.name());
        boolean upcoming = effectiveWhen == MyRidesWhen.UPCOMING;
        List<String> rideStatuses = upcoming
                ? List.of(RideStatus.SCHEDULED.name(), RideStatus.ONGOING.name())
                : List.of(RideStatus.COMPLETED.name(), RideStatus.CANCELLED.name());
        // The organizer's own participation is always JOINED, so ALL can use the rider statuses for both roles.
        String participantRole = switch (effectiveRole) {
            case ORGANIZER -> ParticipantRole.ORGANIZER.name();
            case RIDER -> ParticipantRole.RIDER.name();
            case ALL -> null;
        };

        List<RideEntity> rows = queries.forParticipant(userId, participantRole, participantStatuses, rideStatuses,
                upcoming, after, size + 1);
        CursorPage<RideEntity> page = CursorPage.of(rows, size, ride -> new Cursor(ride.getStartsAt(), ride.getId()).encode());
        return new CursorPage<>(views.toSummaries(page.items(), userId, null, null), page.nextCursor());
    }

    @Override
    @Transactional(readOnly = true)
    public UploadTicket createImageUpload(UUID userId, UUID rideId, String contentType, long sizeBytes) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        if (ride.getImages().size() >= properties.maxImages()) throw new RideErrors.RideImageLimitReachedException();
        return media.createUpload(MediaPurpose.RIDE_IMAGE, rideId, contentType, sizeBytes);
    }

    @Override
    @Transactional
    public RideView addImage(UUID userId, UUID rideId, String mediaKey, Integer width, Integer height) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        boolean alreadyAdded = ride.getImages().stream().anyMatch(image -> image.getMediaKey().equals(mediaKey));
        if (!alreadyAdded) {
            if (ride.getImages().size() >= properties.maxImages()) throw new RideErrors.RideImageLimitReachedException();
            StoredMedia stored = media.confirm(MediaPurpose.RIDE_IMAGE, rideId, mediaKey);
            ride.getImages().add(new RideImageEntity(TimeOrderedIds.newId(), ride, stored.mediaKey(),
                    ride.getImages().size(), width, height, stored.contentType(), userId, clock.instant()));
        }
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView reorderImages(UUID userId, UUID rideId, List<UUID> imageIds) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        List<RideImageEntity> images = ride.getImages();
        if (imageIds.size() != images.size() || new HashSet<>(imageIds).size() != imageIds.size()
                || !images.stream().allMatch(image -> imageIds.contains(image.getId()))) {
            throw new RideErrors.InvalidImageOrderException();
        }
        images.forEach(image -> image.setPosition(imageIds.indexOf(image.getId())));
        images.sort(Comparator.comparingInt(RideImageEntity::getPosition));
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView deleteImage(UUID userId, UUID rideId, UUID imageId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        RideImageEntity image = ride.getImages().stream()
                .filter(candidate -> candidate.getId().equals(imageId))
                .findFirst()
                .orElseThrow(RideErrors.RideImageNotFoundException::new);
        ride.getImages().remove(image);
        for (int i = 0; i < ride.getImages().size(); i++) ride.getImages().get(i).setPosition(i);
        media.deleteAfterCommit(image.getMediaKey());
        return views.toView(ride, userId);
    }

    // ---------------------------------------------------------------- helpers

    private void setWaypoints(RideEntity ride, List<WaypointInput> waypoints) {
        for (int i = 0; i < waypoints.size(); i++) {
            WaypointInput waypoint = waypoints.get(i);
            ride.getWaypoints().add(new RideWaypointEntity(TimeOrderedIds.newId(), ride, i, waypoint.kind(),
                    waypoint.lat(), waypoint.lng(), blankToNull(waypoint.name()), blankToNull(waypoint.placeId())));
        }
    }

    private RideQueries.Box box(RideSearchCriteria criteria) {
        if (criteria.nearLat() == null || criteria.nearLng() == null) {
            if (criteria.radiusKm() != null) throw new RideErrors.InvalidSearchException("radiusKm needs near.");
            return null;
        }
        if (!Geo.validLatLng(criteria.nearLat(), criteria.nearLng())) {
            throw new RideErrors.InvalidSearchException("near is out of range.");
        }
        double radius = criteria.radiusKm() != null ? criteria.radiusKm() : properties.defaultSearchRadiusKm();
        if (radius <= 0 || radius > properties.maxSearchRadiusKm()) {
            throw new RideErrors.InvalidSearchException("radiusKm must be between 0 and " + properties.maxSearchRadiusKm() + ".");
        }
        double latDelta = radius / Geo.KM_PER_DEGREE_LAT;
        double lngDelta = radius / (Geo.KM_PER_DEGREE_LAT * Math.max(0.01, Math.cos(Math.toRadians(criteria.nearLat()))));
        return new RideQueries.Box(
                Math.max(-90, criteria.nearLat() - latDelta), Math.min(90, criteria.nearLat() + latDelta),
                Math.max(-180, criteria.nearLng() - lngDelta), Math.min(180, criteria.nearLng() + lngDelta));
    }

    private static void requireFuture(Instant startsAt, Instant now) {
        if (startsAt == null || !startsAt.isAfter(now)) throw new RideErrors.InvalidRideException("startsAt must be in the future.");
    }

    private static String requireZone(String timeZone) {
        try {
            return ZoneId.of(timeZone).getId();
        } catch (DateTimeException | NullPointerException ex) {
            throw new RideErrors.InvalidRideException("timeZone must be an IANA zone id such as Asia/Kolkata.");
        }
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
