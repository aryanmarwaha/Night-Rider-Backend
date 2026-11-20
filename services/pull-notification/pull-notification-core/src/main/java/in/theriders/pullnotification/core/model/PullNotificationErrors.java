package in.theriders.pullnotification.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public final class PullNotificationErrors {

    private PullNotificationErrors() {
    }

    public static class InvalidBadgeTargetException extends ApiException {
        public InvalidBadgeTargetException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_BADGE_TARGET",
                    "Use HOME, EXPLORE, RIDES, CHAT or PROFILE. The bell clears only by reading notifications.");
        }
    }
}
