package in.theriders.pullnotification.core.web;

import in.theriders.platform.web.CurrentUser;
import in.theriders.pullnotification.api.model.BadgeTarget;
import in.theriders.pullnotification.core.model.NotificationPage;
import in.theriders.pullnotification.core.model.NotificationSummary;
import in.theriders.pullnotification.core.model.PullNotificationErrors;
import in.theriders.pullnotification.core.service.NotificationFeedService;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The caller's in-app notifications (the bell). Text is rendered in the {@code Accept-Language} language when the
 * template has it. The app polls {@code /summary} for the bell and tab dots.
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationsControllerV1 {

    private final NotificationFeedService feed;

    public NotificationsControllerV1(NotificationFeedService feed) {
        this.feed = feed;
    }

    @GetMapping
    public NotificationPage list(@AuthenticationPrincipal Jwt jwt, Locale locale,
                                 @RequestParam(required = false) String cursor,
                                 @RequestParam(required = false) Integer limit) {
        return feed.page(CurrentUser.id(jwt), locale, cursor, limit);
    }

    @GetMapping("/summary")
    public NotificationSummary summary(@AuthenticationPrincipal Jwt jwt) {
        return feed.summary(CurrentUser.id(jwt));
    }

    @PostMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID notificationId) {
        feed.markRead(CurrentUser.id(jwt), notificationId);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@AuthenticationPrincipal Jwt jwt) {
        feed.markAllRead(CurrentUser.id(jwt));
    }

    /** The rider opened that tab: its dot goes away. */
    @PostMapping("/badges/{target}/clear")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearBadge(@AuthenticationPrincipal Jwt jwt, @PathVariable String target) {
        BadgeTarget parsed;
        try {
            parsed = BadgeTarget.valueOf(target.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new PullNotificationErrors.InvalidBadgeTargetException();
        }
        feed.clearBadge(CurrentUser.id(jwt), parsed);
    }
}
