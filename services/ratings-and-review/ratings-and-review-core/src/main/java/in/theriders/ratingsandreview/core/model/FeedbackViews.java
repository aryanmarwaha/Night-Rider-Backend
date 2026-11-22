package in.theriders.ratingsandreview.core.model;

import java.time.Instant;
import java.util.UUID;

/** Response shapes of {@code /api/v1/feedback}. */
public final class FeedbackViews {

    private FeedbackViews() {
    }

    /** @param developerLinkedinUrl null = the app hides "Contact the developer". */
    public record ConfigView(String developerLinkedinUrl) {
    }

    /** The caller's rating; all null when they haven't rated yet. */
    public record MyRatingView(Integer stars, String comment, Instant updatedAt) {
    }

    public record ReportView(UUID id, FeedbackType type, Instant createdAt) {
    }

    /** Optional app / device details sent with feedback (helps reproduce bugs). */
    public record ClientInfo(String appVersion, String osVersion, String deviceModel) {
    }
}
