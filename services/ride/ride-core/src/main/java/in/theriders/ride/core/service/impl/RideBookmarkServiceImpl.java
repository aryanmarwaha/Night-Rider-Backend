package in.theriders.ride.core.service.impl;

import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.ride.core.config.RidesProperties;
import in.theriders.ride.core.model.RideSummaryView;
import in.theriders.ride.core.persistence.entity.RideBookmarkEntity;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.repository.RideBookmarkRepository;
import in.theriders.ride.core.service.RideBookmarkService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideBookmarkServiceImpl implements RideBookmarkService {

    private final RideBookmarkRepository bookmarks;
    private final RideAccess access;
    private final RideViewMapper views;
    private final RidesProperties properties;
    private final Clock clock;

    public RideBookmarkServiceImpl(RideBookmarkRepository bookmarks, RideAccess access, RideViewMapper views,
                                   RidesProperties properties, Clock clock) {
        this.bookmarks = bookmarks;
        this.access = access;
        this.views = views;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void bookmark(UUID userId, UUID rideId) {
        RideEntity ride = access.requireRide(rideId);
        if (bookmarks.findBookmark(rideId, userId).isEmpty()) {
            bookmarks.save(new RideBookmarkEntity(TimeOrderedIds.newId(), ride, userId, clock.instant()));
        }
    }

    @Override
    @Transactional
    public void removeBookmark(UUID userId, UUID rideId) {
        bookmarks.findBookmark(rideId, userId).ifPresent(bookmarks::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<RideSummaryView> list(UUID userId, String cursor, Integer limit) {
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(cursor);
        List<RideBookmarkEntity> rows = after == null
                ? bookmarks.findPage(userId, size + 1)
                : bookmarks.findPageAfter(userId, after.sortKey(), after.id(), size + 1);
        CursorPage<RideBookmarkEntity> page = CursorPage.of(rows, size,
                bookmark -> new Cursor(bookmark.getCreatedAt(), bookmark.getId()).encode());
        List<RideEntity> rides = page.items().stream().map(RideBookmarkEntity::getRide).toList();
        return new CursorPage<>(views.toSummaries(rides, userId, null, null), page.nextCursor());
    }
}
