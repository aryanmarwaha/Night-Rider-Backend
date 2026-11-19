package in.theriders.ride.core.service.impl;

import in.theriders.chat.api.service.ConversationMembershipService;
import in.theriders.ride.core.model.CoRiderView;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.repository.CoRiderRow;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import in.theriders.ride.core.service.CoRiderService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoRiderServiceImpl implements CoRiderService {

    private static final int MAX_LIMIT = 50;
    private static final int MAX_SCAN = 300;

    private final RideParticipantRepository participants;
    private final ConversationMembershipService memberships;
    private final UserLookupService users;

    public CoRiderServiceImpl(RideParticipantRepository participants,
                              ConversationMembershipService memberships,
                              UserLookupService users) {
        this.participants = participants;
        this.memberships = memberships;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoRiderView> coRiders(UUID userId, UUID conversationId, int limit) {
        int size = Math.clamp(limit, 1, MAX_LIMIT);
        Set<UUID> excluded = Set.of();
        if (conversationId != null) {
            if (memberships.activeRole(conversationId, userId).isEmpty()) {
                throw new RideErrors.ConversationNotFoundException();
            }
            excluded = memberships.activeMemberIds(conversationId);
        }
        // Members are filtered after the query, so scan a little further than asked.
        int scan = Math.min(size + excluded.size(), MAX_SCAN);
        Set<UUID> skip = excluded;
        List<CoRiderRow> rows = participants.findCoRiders(userId, scan).stream()
                .filter(row -> !skip.contains(row.getUserId()))
                .toList();
        // Deactivated users are missing from the profile map and dropped here.
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(rows.stream().map(CoRiderRow::getUserId).toList());
        return rows.stream()
                .filter(row -> profiles.containsKey(row.getUserId()))
                .limit(size)
                .map(row -> new CoRiderView(row.getUserId(), profiles.get(row.getUserId()).displayName(),
                        new CoRiderView.SharedRide(row.getRideId(), row.getRideTitle(), row.getStartsAt(),
                                RideStatus.valueOf(row.getRideStatus()))))
                .toList();
    }
}
