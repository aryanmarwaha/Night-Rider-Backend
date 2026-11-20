package in.theriders.media.api.model;

import java.time.Instant;
import java.util.Map;

/**
 * A presigned upload: the client sends the file with {@code method} to {@code uploadUrl}, including every header in
 * {@code headers} exactly as given, before {@code expiresAt}. Afterwards it hands {@code mediaKey} to the API.
 */
public record UploadTicket(
        String mediaKey,
        String uploadUrl,
        String method, Map<String, String> headers,
        Instant expiresAt
) {
}
