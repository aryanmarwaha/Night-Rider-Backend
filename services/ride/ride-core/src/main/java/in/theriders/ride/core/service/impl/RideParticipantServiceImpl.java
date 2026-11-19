package in.theriders.ride.core.service.impl;

import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.ride.core.config.RidesProperties;
import in.theriders.ride.core.model.ParticipantView;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.persistence.entity.JoinPolicy;
import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import in.theriders.ride.core.service.RideParticipantService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seats are counted on the ride row ({@code participantCount}) under its {@code @Version}: concurrent joins for the
 * last seat conflict and only one commits.
 */
@Service
public class RideParticipantServiceImpl implements RideParticipantService {

    private static final Logger log = LoggerFactory.getLogger(RideParticipantServiceImpl.class);

    private final RideParticipantRepository participants;
    private final RideAccess access;
    private final RideViewMapper views;
    private final RideConversationSync conversationSync;
    private final UserLookupService users;
    private final RidesProperties properties;
    private final Clock clock;

    public RideParticipantServiceImpl(RideParticipantRepository participants,
                                      RideAccess access,
                                      RideViewMapper views,
                                      RideConversationSync conversationSync,
                                      UserLookupService users,
                                      RidesProperties properties,
                                      Clock clock) {
        this.participants = participants;
        this.access = access;
        this.views = views;
        this.conversationSync = conversationSync;
        this.users = users;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public RideView join(UUID userId, UUID rideId) {
        RideEntity ride = access.requireRide(rideId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        Instant now = clock.instant();
        RideParticipantEntity participant = participants.findParticipant(rideId, userId).orElse(null);

        if (participant != null) {
            switch (participant.getStatus()) {
                case JOINED, PENDING -> {
                    return views.toView(ride, userId); // already in (or waiting): idempotent
                }
                case REMOVED -> throw new RideErrors.ParticipantRemovedException();
                case LEFT, REJECTED -> {
                    participant.setRequestedAt(now);
                    participant.setLeftAt(null);
                }
            }
        } else {
            participant = participants.save(new RideParticipantEntity(
                    TimeOrderedIds.newId(), ride, userId, ParticipantRole.RIDER, ParticipantStatus.PENDING, now));
        }

        if (ride.getJoinPolicy() == JoinPolicy.OPEN) {
            admit(ride, participant, now);
        } else {
            participant.setStatus(ParticipantStatus.PENDING);
            participant.setJoinedAt(null);
        }
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView leave(UUID userId, UUID rideId) {
        RideEntity ride = access.requireRide(rideId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        if (ride.getOrganizerId().equals(userId)) throw new RideErrors.OrganizerCannotLeaveException();
        RideParticipantEntity participant = participants.findParticipant(rideId, userId)
                .filter(p -> p.getStatus() == ParticipantStatus.JOINED || p.getStatus() == ParticipantStatus.PENDING)
                .orElseThrow(RideErrors.ParticipantNotFoundException::new);
        depart(ride, participant, ParticipantStatus.LEFT);
        return views.toView(ride, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<ParticipantView> list(UUID userId, UUID rideId, ParticipantStatus status, String cursor, Integer limit) {
        RideEntity ride = access.requireRide(rideId);
        ParticipantStatus effective = status != null ? status : ParticipantStatus.JOINED;
        // Pending/rejected/removed lists are the organizer's business only.
        if (effective != ParticipantStatus.JOINED && !ride.getOrganizerId().equals(userId)) {
            throw new RideErrors.NotRideOrganizerException();
        }
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(cursor);
        List<RideParticipantEntity> rows = after == null
                ? participants.findPage(rideId, effective.name(), size + 1)
                : participants.findPageAfter(rideId, effective.name(), after.sortKey(), after.id(), size + 1);
        CursorPage<RideParticipantEntity> page = CursorPage.of(rows, size,
                row -> new Cursor(row.getRequestedAt(), row.getId()).encode());
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(
                page.items().stream().map(RideParticipantEntity::getUserId).toList());
        return new CursorPage<>(page.items().stream()
                .filter(row -> profiles.containsKey(row.getUserId()))
                .map(row -> toView(row, profiles.get(row.getUserId())))
                .toList(), page.nextCursor());
    }

    @Override
    @Transactional
    public ParticipantView approve(UUID userId, UUID rideId, UUID participantUserId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        RideParticipantEntity participant = requirePending(rideId, participantUserId);
        admit(ride, participant, clock.instant());
        return toView(participant);
    }

    @Override
    @Transactional
    public ParticipantView reject(UUID userId, UUID rideId, UUID participantUserId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        RideParticipantEntity participant = requirePending(rideId, participantUserId);
        participant.setStatus(ParticipantStatus.REJECTED);
        return toView(participant);
    }

    @Override
    @Transactional
    public void remove(UUID userId, UUID rideId, UUID participantUserId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        if (participantUserId.equals(userId)) throw new RideErrors.OrganizerCannotLeaveException();
        RideParticipantEntity participant = participants.findParticipant(rideId, participantUserId)
                .filter(p -> p.getStatus() == ParticipantStatus.JOINED || p.getStatus() == ParticipantStatus.PENDING)
                .orElseThrow(RideErrors.ParticipantNotFoundException::new);
        depart(ride, participant, ParticipantStatus.REMOVED);
    }

    // ---------------------------------------------------------------- helpers

    private void admit(RideEntity ride, RideParticipantEntity participant, Instant now) {
        if (ride.isFull()) throw new RideErrors.RideFullException();
        ride.setParticipantCount(ride.getParticipantCount() + 1);
        participant.setStatus(ParticipantStatus.JOINED);
        participant.setJoinedAt(now);
        conversationSync.onJoined(ride, participant);
        log.info("rides.rider_joined rideId={}", ride.getId());
    }

    private void depart(RideEntity ride, RideParticipantEntity participant, ParticipantStatus newStatus) {
        boolean wasJoined = participant.isJoined();
        participant.setStatus(newStatus);
        participant.setLeftAt(clock.instant());
        if (wasJoined) {
            ride.setParticipantCount(ride.getParticipantCount() - 1);
            conversationSync.onDeparted(ride, participant);
        }
    }

    private RideParticipantEntity requirePending(UUID rideId, UUID participantUserId) {
        RideParticipantEntity participant = participants.findParticipant(rideId, participantUserId)
                .orElseThrow(RideErrors.ParticipantNotFoundException::new);
        if (participant.getStatus() != ParticipantStatus.PENDING) throw new RideErrors.ParticipantNotPendingException();
        return participant;
    }

    private ParticipantView toView(RideParticipantEntity participant) {
        UserPublicProfile profile = users.findPublicProfiles(List.of(participant.getUserId())).get(participant.getUserId());
        return toView(participant, profile);
    }

    private static ParticipantView toView(RideParticipantEntity row, UserPublicProfile profile) {
        return new ParticipantView(row.getUserId(), profile == null ? null : profile.displayName(), row.getRole(),
                row.getStatus(), row.getRequestedAt(), row.getJoinedAt());
    }
}
