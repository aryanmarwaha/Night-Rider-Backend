package in.theriders.pushnotification.core.service.impl;

import com.google.auth.oauth2.GoogleCredentials;
import in.theriders.pushnotification.api.model.PushMessage;
import in.theriders.pushnotification.core.service.PushSender;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * FCM HTTP v1 sender: one request per token, authenticated with a service-account OAuth2 token. Tokens that FCM
 * reports as gone (404 UNREGISTERED, 400 INVALID_ARGUMENT on the token) are returned for deletion.
 */
public class FcmPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);
    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private final GoogleCredentials credentials;
    private final RestClient http;
    private final String sendUrl;

    public FcmPushSender(Path credentialsFile, String projectId) throws IOException {
        try (InputStream in = Files.newInputStream(credentialsFile)) {
            this.credentials = GoogleCredentials.fromStream(in).createScoped(List.of(SCOPE));
        }
        this.http = RestClient.create();
        this.sendUrl = "https://fcm.googleapis.com/v1/projects/" + projectId + "/messages:send";
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public Set<String> send(Collection<String> tokens, PushMessage message) {
        String bearer = accessToken();
        Set<String> invalid = new HashSet<>();
        for (String token : tokens) {
            try {
                http.post()
                        .uri(sendUrl)
                        .header("Authorization", "Bearer " + bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("message", body(token, message)))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientResponseException ex) {
                HttpStatusCode status = ex.getStatusCode();
                String error = ex.getResponseBodyAsString();
                if (status.value() == 404 || (status.value() == 400 && error.contains("INVALID_ARGUMENT"))
                        || error.contains("UNREGISTERED")) {
                    invalid.add(token);
                } else {
                    log.warn("push.fcm_error status={}", status.value());
                }
            }
        }
        return invalid;
    }

    private Map<String, Object> body(String token, PushMessage message) {
        Map<String, String> data = new HashMap<>(message.data());
        data.put("type", message.type());
        // FCM data values must be strings: silent messages (no title/body) leave them out.
        if (message.title() != null) data.put("title", message.title());
        if (message.body() != null) data.put("body", message.body());
        Map<String, Object> android = new HashMap<>();
        android.put("priority", "HIGH");
        if (message.collapseKey() != null) android.put("collapse_key", message.collapseKey());
        return Map.of("token", token, "data", data, "android", android);
    }

    private String accessToken() {
        try {
            credentials.refreshIfExpired();
            return credentials.getAccessToken().getTokenValue();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not get an FCM access token", ex);
        }
    }
}
