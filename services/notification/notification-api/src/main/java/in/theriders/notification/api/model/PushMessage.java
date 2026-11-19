package in.theriders.notification.api.model;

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
 */
public record PushMessage(String type, String title, String body, Map<String, String> data, String collapseKey) {

    public PushMessage {
        data = data == null ? Map.of() : Map.copyOf(data);
    }
}
