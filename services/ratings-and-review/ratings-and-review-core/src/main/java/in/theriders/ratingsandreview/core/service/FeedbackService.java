package in.theriders.ratingsandreview.core.service;

import in.theriders.ratingsandreview.core.model.FeedbackType;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ClientInfo;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ConfigView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.MyRatingView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ReportView;
import java.util.UUID;

/** App feedback: one updatable star rating per rider, plus bug reports and suggestions. */
public interface FeedbackService {

    ConfigView config();

    MyRatingView myRating(UUID userId);

    /** Creates or updates the caller's rating. {@code comment} is optional. */
    MyRatingView rate(UUID userId, int stars, String comment, ClientInfo client);

    /** A bug report or a suggestion (not RATING). Limited per rider per day. */
    ReportView report(UUID userId, FeedbackType type, String message, ClientInfo client);
}
