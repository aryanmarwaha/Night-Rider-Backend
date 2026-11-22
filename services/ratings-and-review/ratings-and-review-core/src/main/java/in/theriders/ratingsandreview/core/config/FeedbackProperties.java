package in.theriders.ratingsandreview.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code theriders.feedback.*} (config/ratings-and-review.properties). */
@ConfigurationProperties(prefix = "theriders.feedback")
public record FeedbackProperties(
        String developerLinkedinUrl,
        int maxReportsPerDay,
        int minMessageLength,
        int maxMessageLength,
        int maxRatingCommentLength) {

    public FeedbackProperties {
        if (developerLinkedinUrl != null && developerLinkedinUrl.isBlank()) developerLinkedinUrl = null;
        if (maxReportsPerDay <= 0) maxReportsPerDay = 10;
        if (minMessageLength <= 0) minMessageLength = 10;
        if (maxMessageLength <= 0) maxMessageLength = 2000;
        if (maxRatingCommentLength <= 0) maxRatingCommentLength = 1000;
    }
}
