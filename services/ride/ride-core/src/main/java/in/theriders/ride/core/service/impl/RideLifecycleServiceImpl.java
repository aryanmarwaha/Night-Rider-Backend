package in.theriders.ride.core.service.impl;

import in.theriders.ride.core.config.RidesProperties;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.service.RideLifecycleService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideLifecycleServiceImpl implements RideLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(RideLifecycleServiceImpl.class);

    private final RideAccess access;
    private final RideViewMapper views;
    private final RidesProperties properties;
    private final Clock clock;

    public RideLifecycleServiceImpl(RideAccess access, RideViewMapper views, RidesProperties properties, Clock clock) {
        this.access = access;
        this.views = views;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public RideView start(UUID userId, UUID rideId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        Instant now = clock.instant();
        if (now.isBefore(ride.getStartsAt().minus(properties.startWindow()))) throw new RideErrors.RideStartTooEarlyException();
        ride.setStatus(RideStatus.ONGOING);
        ride.setStartedAt(now);
        log.info("rides.started rideId={}", rideId);
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView complete(UUID userId, UUID rideId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.ONGOING);
        ride.setStatus(RideStatus.COMPLETED);
        ride.setCompletedAt(clock.instant());
        log.info("rides.completed rideId={}", rideId);
        return views.toView(ride, userId);
    }

    @Override
    @Transactional
    public RideView cancel(UUID userId, UUID rideId) {
        RideEntity ride = access.requireOrganizedBy(rideId, userId);
        RideAccess.requireStatus(ride, RideStatus.SCHEDULED);
        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancelledAt(clock.instant());
        log.info("rides.cancelled rideId={}", rideId);
        return views.toView(ride, userId);
    }
}
