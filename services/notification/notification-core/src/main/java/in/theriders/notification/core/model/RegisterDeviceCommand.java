package in.theriders.notification.core.model;

import in.theriders.notification.core.persistence.entity.DevicePlatform;

public record RegisterDeviceCommand(String pushToken, DevicePlatform platform, String appVersion) {
}
