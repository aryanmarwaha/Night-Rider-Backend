package in.theriders.ratingsandreview.core.model;

/** Kinds of app feedback. A rider has at most one RATING (updated in place); reports are new rows. */
public enum FeedbackType {
    RATING,
    BUG,
    SUGGESTION
}
