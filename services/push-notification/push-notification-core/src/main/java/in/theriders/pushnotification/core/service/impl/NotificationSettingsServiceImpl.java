package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.core.model.NotificationSettings;
import in.theriders.pushnotification.core.persistence.entity.NotificationPreferenceEntity;
import in.theriders.pushnotification.core.persistence.repository.NotificationPreferenceRepository;
import in.theriders.pushnotification.core.service.NotificationSettingsService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationSettingsServiceImpl implements NotificationSettingsService {

    private final NotificationPreferenceRepository preferences;

    public NotificationSettingsServiceImpl(NotificationPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSettings get(UUID userId) {
        return preferences.findById(userId).map(NotificationSettingsServiceImpl::view)
                .orElse(new NotificationSettings(true, true));
    }

    @Override
    @Transactional
    public NotificationSettings update(UUID userId, Boolean chatPush, Boolean showPreview) {
        NotificationPreferenceEntity entity = preferences.findById(userId)
                .orElseGet(() -> preferences.save(new NotificationPreferenceEntity(userId)));
        if (chatPush != null) entity.setChatPush(chatPush);
        if (showPreview != null) entity.setShowPreview(showPreview);
        return view(entity);
    }

    private static NotificationSettings view(NotificationPreferenceEntity entity) {
        return new NotificationSettings(entity.isChatPush(), entity.isShowPreview());
    }
}
