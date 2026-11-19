package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.model.ConversationLinkCommand;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.service.RideConversationService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideConversationServiceImpl implements RideConversationService {

    private final RideAccess access;
    private final RideConversationSync sync;
    private final RideViewMapper views;

    public RideConversationServiceImpl(RideAccess access, RideConversationSync sync, RideViewMapper views) {
        this.access = access;
        this.sync = sync;
        this.views = views;
    }

    @Override
    @Transactional
    public RideView link(UUID userId, UUID rideId, ConversationLinkCommand command) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        sync.link(ride, userId, command);
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView unlink(UUID userId, UUID rideId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED, RideStatus.ONGOING);
        sync.unlink(ride);
        return views.toView(ride, userId);
    }
}
