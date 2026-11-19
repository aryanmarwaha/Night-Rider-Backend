package in.theriders.ride.core.service;

import in.theriders.ride.core.model.CoRiderView;
import java.util.List;
import java.util.UUID;

/** Riders the viewer shares rides with: suggestions when adding chat members. */
public interface CoRiderService {

    /**
     * Co-riders, newest shared ride first. With {@code conversationId}, the viewer must be an active member of it
     * (otherwise 404) and its active members are left out.
     */
    List<CoRiderView> coRiders(UUID userId, UUID conversationId, int limit);
}
