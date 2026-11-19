package in.theriders.platform.common;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/**
 * Keyset position {@code (sortKey, id)} encoded as an opaque base64url string, so clients never depend on its shape.
 */
public record Cursor(Instant sortKey, UUID id) {

    public String encode() {
        String raw = sortKey.toEpochMilli() + ":" + sortKey.getNano() + ":" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /** Returns null for a null/blank cursor (first page). */
    public static Cursor decode(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            String raw = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
            String[] parts = raw.split(":", 3);
            Instant sortKey = Instant.ofEpochMilli(Long.parseLong(parts[0])).plusNanos(Long.parseLong(parts[1]) % 1_000_000);
            return new Cursor(sortKey, UUID.fromString(parts[2]));
        } catch (RuntimeException ex) {
            throw new InvalidCursorException();
        }
    }

    public static class InvalidCursorException extends ApiException {
        public InvalidCursorException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "The pagination cursor is invalid.");
        }
    }
}
