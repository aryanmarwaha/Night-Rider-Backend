package in.theriders.identity.core.config;

import in.theriders.platform.web.PublicEndpoint;
import in.theriders.platform.web.PublicEndpointsContributor;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

/** The login steps are called before the user has an access token. */
@Component
public class IdentityPublicEndpoints implements PublicEndpointsContributor {

    @Override
    public List<PublicEndpoint> publicEndpoints() {
        return List.of(
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/identify"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/identify/send-otp"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/verify/password"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/otp/request"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/otp/resend"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/otp/verify"),
                new PublicEndpoint(HttpMethod.POST, "/api/v1/auth/google"));
    }
}
