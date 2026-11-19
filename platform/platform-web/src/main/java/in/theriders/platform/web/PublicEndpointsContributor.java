package in.theriders.platform.web;

import java.util.List;

/**
 * Implemented by a module (as a Spring bean) to declare its own public endpoints, so the security configuration
 * doesn't need to know every module's paths. Everything not declared public requires authentication.
 */
public interface PublicEndpointsContributor {

    List<PublicEndpoint> publicEndpoints();
}
