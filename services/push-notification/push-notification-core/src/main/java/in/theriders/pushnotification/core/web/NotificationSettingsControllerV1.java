package in.theriders.pushnotification.core.web;

import in.theriders.pushnotification.core.model.NotificationSettings;
import in.theriders.pushnotification.core.service.NotificationSettingsService;
import in.theriders.pushnotification.core.web.dto.UpdateNotificationSettingsRequest;
import in.theriders.platform.web.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's notification switches. Per-chat mute lives on the conversation ({@code PATCH /conversations/{id}/me}). */
@RestController
@RequestMapping("/api/v1/users/me/notification-settings")
public class NotificationSettingsControllerV1 {

    private final NotificationSettingsService settings;

    public NotificationSettingsControllerV1(NotificationSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    public NotificationSettings get(@AuthenticationPrincipal Jwt jwt) {
        return settings.get(CurrentUser.id(jwt));
    }

    @PutMapping
    public NotificationSettings update(@AuthenticationPrincipal Jwt jwt,
                                       @RequestBody UpdateNotificationSettingsRequest request) {
        return settings.update(CurrentUser.id(jwt), request.chatPush(), request.showPreview());
    }
}
