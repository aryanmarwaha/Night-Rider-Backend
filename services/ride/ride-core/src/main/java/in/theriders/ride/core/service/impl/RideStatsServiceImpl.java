package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.model.RideStatsView;
import in.theriders.ride.core.persistence.repository.RideStatsRepository;
import in.theriders.ride.core.service.RideStatsService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideStatsServiceImpl implements RideStatsService {

    /** Look a little past the first co-rider in case the top ones were deactivated. */
    private static final int TOP_SCAN = 5;

    private final RideStatsRepository stats;
    private final UserLookupService users;

    public RideStatsServiceImpl(RideStatsRepository stats, UserLookupService users) {
        this.stats = stats;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public RideStatsView stats(UUID viewerId, UUID userId) {
        RideStatsRepository.Totals totals = stats.completedTotals(userId);
        long crew = stats.crewCount(userId);
        if (!userId.equals(viewerId)) {
            return new RideStatsView(userId, totals.getRides(), totals.getDistanceMeters(), crew,
                    stats.ridesTogether(viewerId, userId), null, null, null);
        }
        return new RideStatsView(userId, totals.getRides(), totals.getDistanceMeters(), crew, null,
                stats.upcomingCount(userId), stats.savedCount(userId), topCoRider(userId));
    }

    private RideStatsView.TopCoRider topCoRider(UUID userId) {
        List<RideStatsRepository.CoRiderCount> top = stats.topCoRiders(userId, TOP_SCAN);
        if (top.isEmpty()) return null;
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(
                top.stream().map(RideStatsRepository.CoRiderCount::getUserId).toList());
        return top.stream()
                .filter(row -> profiles.containsKey(row.getUserId()))
                .findFirst()
                .map(row -> new RideStatsView.TopCoRider(row.getUserId(),
                        profiles.get(row.getUserId()).displayName(), row.getRides()))
                .orElse(null);
    }
}
