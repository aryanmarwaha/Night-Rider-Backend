package in.theriders.ratingsandreview.core.config;

import in.theriders.platform.web.PublicEndpoint;
import in.theriders.platform.web.PublicEndpointsContributor;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

/** The feedback screen's config (developer contact link) is public; sending feedback needs a login. */
@Component
public class FeedbackPublicEndpoints implements PublicEndpointsContributor {

    @Override
    public List<PublicEndpoint> publicEndpoints() {
        return List.of(new PublicEndpoint(HttpMethod.GET, "/api/v1/feedback/config"));
    }
}
