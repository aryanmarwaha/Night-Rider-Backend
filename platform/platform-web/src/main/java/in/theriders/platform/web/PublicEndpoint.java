package in.theriders.platform.web;

import org.springframework.http.HttpMethod;

/**
 * A request anyone may make without an access token (Spring path pattern, e.g.
 * {@code /api/v1/rides/{rideId:[0-9a-fA-F-]{36}}}). A token, when sent, is still validated.
 */
public record PublicEndpoint(HttpMethod method, String pattern) {
}
