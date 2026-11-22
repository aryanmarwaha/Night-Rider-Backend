package in.theriders.ratingsandreview.core.web;

import in.theriders.platform.web.CurrentUser;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ConfigView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.MyRatingView;
import in.theriders.ratingsandreview.core.model.FeedbackViews.ReportView;
import in.theriders.ratingsandreview.core.service.FeedbackService;
import in.theriders.ratingsandreview.core.web.dto.FeedbackRequests.RateRequest;
import in.theriders.ratingsandreview.core.web.dto.FeedbackRequests.ReportRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * App feedback (the "Feedback" screen): config with the developer contact link (public), the caller's star rating,
 * and bug reports / suggestions.
 */
@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackControllerV1 {

    private final FeedbackService feedback;

    public FeedbackControllerV1(FeedbackService feedback) {
        this.feedback = feedback;
    }

    @GetMapping("/config")
    public ConfigView config() {
        return feedback.config();
    }

    @GetMapping("/rating")
    public MyRatingView myRating(@AuthenticationPrincipal Jwt jwt) {
        return feedback.myRating(CurrentUser.id(jwt));
    }

    @PutMapping("/rating")
    public MyRatingView rate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RateRequest request) {
        return feedback.rate(CurrentUser.id(jwt), request.stars(), request.comment(), request.client());
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportView report(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReportRequest request) {
        return feedback.report(CurrentUser.id(jwt), request.type(), request.message(), request.client());
    }
}
