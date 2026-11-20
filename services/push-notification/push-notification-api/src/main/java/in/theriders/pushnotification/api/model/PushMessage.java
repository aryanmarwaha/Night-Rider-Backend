package in.theriders.pushnotification.api.model;

import java.util.Map;

/**
 * A push notification. Sent as an FCM <em>data</em> message so the app decides how to show it (and can drop it
 * while the conversation is open).
 *
 * @param type      what it is about, e.g. {@code chat.message}; also sent in {@code data.type}
 * @param title     short title (e.g. the conversation name)
 * @param body      one-line preview; never secrets
 * @param data      extra string fields for the app (ids for deep links)
 * @param collapseKey groups/replaces notifications on the device (e.g. the conversation id); may be null
 * @param neutralBody body for users who turned message previews off (e.g. "New message"); null = always send
 *                    {@code body}
 */
public record PushMessage(String type, String title, String body, Map<String, String> data, String collapseKey,
                          String neutralBody) {

    public PushMessage {
        data = data == null ? Map.of() : Map.copyOf(data);
    }

    public PushMessage(String type, String title, String body, Map<String, String> data, String collapseKey) {
        this(type, title, body, data, collapseKey, null);
    }

    /** Same message with {@code neutralBody} as the body (previews off). */
    public PushMessage withoutPreview() {
        return neutralBody == null ? this : new PushMessage(type, title, neutralBody, data, collapseKey, null);
    }
}
