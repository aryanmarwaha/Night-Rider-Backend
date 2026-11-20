package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.api.model.Notification;

/** Log-safe recipient masking: {@code r***@example.com}, {@code *******3210}. */
final class Recipients {

    private Recipients() {
    }

    static String mask(Notification notification) {
        String value = notification.recipient();
        return switch (notification.channel()) {
            case EMAIL -> {
                int at = value.indexOf('@');
                yield at <= 0 ? "***" : value.charAt(0) + "***" + value.substring(at);
            }
            case SMS -> {
                int visible = Math.max(value.length() - 4, 0);
                yield "*".repeat(visible) + value.substring(visible);
            }
        };
    }
}
