package in.theriders.ratingsandreview.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

public final class FeedbackErrors {

    private FeedbackErrors() {
    }

    public static class InvalidFeedbackException extends ApiException {
        public InvalidFeedbackException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_FEEDBACK", message);
        }
    }

    public static class FeedbackLimitException extends ApiException {
        public FeedbackLimitException() {
            super(HttpStatus.TOO_MANY_REQUESTS, "FEEDBACK_LIMIT",
                    "Thanks! You've sent a lot of feedback today. Try again tomorrow.");
        }
    }
}
