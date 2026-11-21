package in.theriders.ride.core.service;

import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import in.theriders.ride.core.model.CreateRideCommand;
import in.theriders.ride.core.model.CreateRideResult;
import in.theriders.ride.core.model.MyRidesRole;
import in.theriders.ride.core.model.MyRidesWhen;
import in.theriders.ride.core.model.RideCountView;
import in.theriders.ride.core.model.RideSearchCriteria;
import in.theriders.ride.core.model.RideSummaryView;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.model.RouteInput;
import in.theriders.ride.core.model.UpdateRideCommand;
import java.util.List;
import java.util.UUID;

/**
 * Ride CRUD, route, images and searches. {@code userId} is always the caller; {@code viewerId} is the caller on
 * public endpoints and null for guests.
 */
public interface RideService {

    /**
     * {@code idempotencyKey} (nullable): when the same organizer already created a ride with this key, that ride is
     * returned with {@code created=false} and nothing else happens.
     */
    CreateRideResult create(UUID userId, String idempotencyKey, CreateRideCommand command);

    RideView get(UUID viewerId, UUID rideId);

    /** Organizer only, SCHEDULED rides only. */
    RideView update(UUID userId, UUID rideId, UpdateRideCommand command);

    /** Organizer only, SCHEDULED rides only. Replaces polyline and all waypoints. */
    RideView replaceRoute(UUID userId, UUID rideId, RouteInput route);

    /** Public. Filtering by {@code conversationId} needs a logged-in member. */
    CursorPage<RideSummaryView> search(UUID viewerId, RideSearchCriteria criteria);

    /** Number of rides {@link #search} would return (cursor and limit ignored), capped. */
    RideCountView count(UUID viewerId, RideSearchCriteria criteria);

    CursorPage<RideSummaryView> mine(UUID userId, MyRidesRole role, MyRidesWhen when, String cursor, Integer limit);

    UploadTicket createImageUpload(UUID userId, UUID rideId, String contentType, long sizeBytes);

    RideView addImage(UUID userId, UUID rideId, String mediaKey, Integer width, Integer height);

    /** {@code imageIds} must list every image of the ride once; the first becomes the cover. */
    RideView reorderImages(UUID userId, UUID rideId, List<UUID> imageIds);

    RideView deleteImage(UUID userId, UUID rideId, UUID imageId);
}
