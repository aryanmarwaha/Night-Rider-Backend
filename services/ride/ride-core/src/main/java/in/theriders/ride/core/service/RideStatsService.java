package in.theriders.ride.core.service;

import in.theriders.ride.core.model.RideStatsView;
import java.util.UUID;

public interface RideStatsService {

    /** Stats of {@code userId} as seen by {@code viewerId} (own stats when they are equal). */
    RideStatsView stats(UUID viewerId, UUID userId);
}
