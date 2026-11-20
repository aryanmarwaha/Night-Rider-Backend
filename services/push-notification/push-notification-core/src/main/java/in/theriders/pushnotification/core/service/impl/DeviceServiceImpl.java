package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.core.model.RegisterDeviceCommand;
import in.theriders.pushnotification.core.persistence.entity.UserDeviceEntity;
import in.theriders.pushnotification.core.persistence.repository.UserDeviceRepository;
import in.theriders.pushnotification.core.service.DeviceService;
import in.theriders.platform.common.TimeOrderedIds;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceServiceImpl implements DeviceService {

    private final UserDeviceRepository devices;
    private final Clock clock;

    public DeviceServiceImpl(UserDeviceRepository devices, Clock clock) {
        this.devices = devices;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void register(UUID userId, RegisterDeviceCommand command) {
        Instant now = clock.instant();
        devices.findByPushToken(command.pushToken()).ifPresentOrElse(device -> {
            device.setUserId(userId);
            device.setPlatform(command.platform());
            device.setAppVersion(command.appVersion());
            device.setLastSeenAt(now);
        }, () -> devices.save(new UserDeviceEntity(
                TimeOrderedIds.newId(), userId, command.pushToken(), command.platform(), command.appVersion(), now)));
    }

    @Override
    @Transactional
    public void unregister(UUID userId, String pushToken) {
        devices.deleteForUser(userId, pushToken);
    }
}
