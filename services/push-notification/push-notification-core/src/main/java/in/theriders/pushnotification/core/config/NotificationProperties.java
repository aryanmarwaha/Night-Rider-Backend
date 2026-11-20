package in.theriders.pushnotification.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Notification settings, bound from {@code theriders.notifications.*}. SMTP server settings live under {@code spring.mail.*}. */
@ConfigurationProperties(prefix = "theriders.notifications")
public record NotificationProperties(@DefaultValue EmailProperties email, @DefaultValue PushProperties push) {

    /**
     * @param from     sender address, e.g. {@code no-reply@theriders.in} (must be allowed by the SMTP relay)
     * @param fromName display name shown to recipients
     */
    public record EmailProperties(
            @DefaultValue("no-reply@theriders.in") String from,
            @DefaultValue("The Riders") String fromName) {
    }

    /**
     * FCM push. Push is enabled only when both are set; otherwise pushes are dropped.
     *
     * @param fcmCredentialsFile path to a Firebase service-account JSON (never committed)
     * @param fcmProjectId       Firebase project id
     */
    public record PushProperties(String fcmCredentialsFile, String fcmProjectId) {

        public boolean enabled() {
            return fcmCredentialsFile != null && !fcmCredentialsFile.isBlank() && fcmProjectId != null && !fcmProjectId.isBlank();
        }
    }
}
