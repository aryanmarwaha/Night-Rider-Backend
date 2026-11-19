package in.theriders.chat.core.config;

import in.theriders.platform.web.PublicEndpoint;
import in.theriders.platform.web.PublicEndpointsContributor;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

/**
 * The WebSocket upgrade request carries no bearer token; the session is authenticated on the STOMP CONNECT frame
 * instead (see {@link StompAuthInterceptor}).
 */
@Component
public class ChatPublicEndpoints implements PublicEndpointsContributor {

    @Override
    public List<PublicEndpoint> publicEndpoints() {
        return List.of(new PublicEndpoint(HttpMethod.GET, "/ws"));
    }
}
