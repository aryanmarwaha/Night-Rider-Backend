package in.theriders.pushnotification.core.service;

import in.theriders.pushnotification.core.model.NotificationSettings;
import java.util.UUID;

/** The caller's notification settings ({@code /api/v1/users/me/notification-settings}). */
public interface NotificationSettingsService {

    NotificationSettings get(UUID userId);

    /** Null fields are left unchanged. */
    NotificationSettings update(UUID userId, Boolean chatPush, Boolean showPreview);
}
