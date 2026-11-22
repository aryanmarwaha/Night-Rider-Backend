package in.theriders.ratingsandreview.core.service.impl;

import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.ratingsandreview.core.config.FeedbackProperties;
import in.theriders.ratingsandreview.core.model.FeedbackErrors;
import in.theriders.ratingsandreview.core.model.FeedbackType;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ClientInfo;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ConfigView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.MyRatingView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ReportView;
import in.theriders.ratingsandreview.core.persistence.entity.AppFeedbackEntity;
import in.theriders.ratingsandreview.core.persistence.repository.AppFeedbackRepository;
import in.theriders.ratingsandreview.core.service.FeedbackService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Never logs feedback text (it may contain personal details); only ids, type and stars. */
@Service
class FeedbackServiceImpl implements FeedbackService {

    private static final Logger log = LoggerFactory.getLogger(FeedbackServiceImpl.class);
    private static final List<FeedbackType> REPORT_TYPES = List.of(FeedbackType.BUG, FeedbackType.SUGGESTION);

    private final AppFeedbackRepository feedback;
    private final FeedbackProperties properties;
    private final Clock clock;

    FeedbackServiceImpl(AppFeedbackRepository feedback, FeedbackProperties properties, Clock clock) {
        this.feedback = feedback;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public ConfigView config() {
        return new ConfigView(properties.developerLinkedinUrl());
    }

    @Override
    @Transactional(readOnly = true)
    public MyRatingView myRating(UUID userId) {
        return feedback.findFirstByUserIdAndTypeOrderByCreatedAtDesc(userId, FeedbackType.RATING)
                .map(FeedbackServiceImpl::ratingView)
                .orElse(new MyRatingView(null, null, null));
    }

    @Override
    @Transactional
    public MyRatingView rate(UUID userId, int stars, String comment, ClientInfo client) {
        if (stars < 1 || stars > 5) throw new FeedbackErrors.InvalidFeedbackException("stars must be 1 to 5.");
        String text = blankToNull(comment);
        if (text != null && text.length() > properties.maxRatingCommentLength()) {
            throw new FeedbackErrors.InvalidFeedbackException(
                    "comment must be at most " + properties.maxRatingCommentLength() + " characters.");
        }
        Instant now = clock.instant();
        AppFeedbackEntity rating = feedback.findFirstByUserIdAndTypeOrderByCreatedAtDesc(userId, FeedbackType.RATING)
                .orElseGet(() -> new AppFeedbackEntity(TimeOrderedIds.newId(), userId, FeedbackType.RATING, now));
        rating.setStars(stars);
        rating.setMessage(text);
        rating.setUpdatedAt(now);
        applyClient(rating, client);
        feedback.save(rating);
        log.info("feedback.rated id={} stars={}", rating.getId(), stars);
        return ratingView(rating);
    }

    @Override
    @Transactional
    public ReportView report(UUID userId, FeedbackType type, String message, ClientInfo client) {
        if (type == null || type == FeedbackType.RATING) {
            throw new FeedbackErrors.InvalidFeedbackException("type must be BUG or SUGGESTION.");
        }
        String text = blankToNull(message);
        if (text == null || text.length() < properties.minMessageLength()) {
            throw new FeedbackErrors.InvalidFeedbackException(
                    "message must be at least " + properties.minMessageLength() + " characters.");
        }
        if (text.length() > properties.maxMessageLength()) {
            throw new FeedbackErrors.InvalidFeedbackException(
                    "message must be at most " + properties.maxMessageLength() + " characters.");
        }
        Instant now = clock.instant();
        long recent = feedback.countByUserIdAndTypeInAndCreatedAtAfter(userId, REPORT_TYPES, now.minus(Duration.ofDays(1)));
        if (recent >= properties.maxReportsPerDay()) throw new FeedbackErrors.FeedbackLimitException();

        AppFeedbackEntity report = new AppFeedbackEntity(TimeOrderedIds.newId(), userId, type, now);
        report.setMessage(text);
        applyClient(report, client);
        feedback.save(report);
        log.info("feedback.reported id={} type={}", report.getId(), type);
        return new ReportView(report.getId(), type, now);
    }

    private static MyRatingView ratingView(AppFeedbackEntity rating) {
        return new MyRatingView(rating.getStars(), rating.getMessage(), rating.getUpdatedAt());
    }

    private static void applyClient(AppFeedbackEntity entity, ClientInfo client) {
        if (client == null) return;
        entity.setAppVersion(clip(client.appVersion(), 40));
        entity.setOsVersion(clip(client.osVersion(), 40));
        entity.setDeviceModel(clip(client.deviceModel(), 80));
    }

    private static String clip(String value, int max) {
        String text = blankToNull(value);
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
