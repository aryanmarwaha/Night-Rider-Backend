package in.theriders.pushnotification.core.model;

import in.theriders.pushnotification.core.persistence.entity.DevicePlatform;

public record RegisterDeviceCommand(String pushToken, DevicePlatform platform, String appVersion) {
}
