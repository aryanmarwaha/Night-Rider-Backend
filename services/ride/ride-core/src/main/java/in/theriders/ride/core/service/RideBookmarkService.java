package in.theriders.ride.core.service;

import in.theriders.platform.common.CursorPage;
import in.theriders.ride.core.model.RideSummaryView;
import java.util.UUID;

/** Saved rides. All methods need a logged-in user and are idempotent. */
public interface RideBookmarkService {

    void bookmark(UUID userId, UUID rideId);

    void removeBookmark(UUID userId, UUID rideId);

    /** Newest bookmark first. */
    CursorPage<RideSummaryView> list(UUID userId, String cursor, Integer limit);
}
