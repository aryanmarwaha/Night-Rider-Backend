package in.theriders.ratingsandreview.core.web.dto;

import in.theriders.ratingsandreview.core.model.FeedbackType;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ClientInfo;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies of {@code /api/v1/feedback}. Device details are optional. */
public final class FeedbackRequests {

    private FeedbackRequests() {
    }

    public record RateRequest(
            @NotNull @Min(1) @Max(5) Integer stars,
            @Size(max = 1000) String comment,
            @Size(max = 40) String appVersion,
            @Size(max = 40) String osVersion,
            @Size(max = 80) String deviceModel) {

        public ClientInfo client() {
            return new ClientInfo(appVersion, osVersion, deviceModel);
        }
    }

    /** {@code type}: BUG or SUGGESTION. */
    public record ReportRequest(
            @NotNull FeedbackType type,
            @NotBlank @Size(max = 2000) String message,
            @Size(max = 40) String appVersion,
            @Size(max = 40) String osVersion,
            @Size(max = 80) String deviceModel) {

        public ClientInfo client() {
            return new ClientInfo(appVersion, osVersion, deviceModel);
        }
    }
}
