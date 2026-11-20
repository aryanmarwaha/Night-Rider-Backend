package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.persistence.entity.OtpPurpose;
import in.theriders.identity.core.service.OtpDispatcher;
import in.theriders.pushnotification.api.model.Notification;
import in.theriders.pushnotification.api.service.NotificationService;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Identity owns the OTP wording; delivery goes through {@link NotificationService} (email over SMTP, SMS via the
 * notification service's SMS sender). Never logs the code.
 */
@Component
public class OtpDispatcherImpl implements OtpDispatcher {

    private static final String APP_NAME = "The Riders";

    private final NotificationService notificationService;

    public OtpDispatcherImpl(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void deliver(NormalizedIdentifier identifier, String code, OtpPurpose purpose, Duration expiresIn) {
        long minutes = Math.max(1, expiresIn.toMinutes());
        Notification notification = switch (identifier.type()) {
            case EMAIL -> Notification.email(
                    identifier.value(),
                    code + " is your " + APP_NAME + " verification code",
                    emailText(code, purpose, minutes),
                    emailHtml(code, purpose, minutes));
            case PHONE -> Notification.sms(
                    identifier.value(),
                    code + " is your " + APP_NAME + " " + purposeLabel(purpose) + " code. Valid for " + minutes
                            + " min. Don't share it with anyone.");
        };
        notificationService.send(notification);
    }

    private static String emailText(String code, OtpPurpose purpose, long minutes) {
        return "Your " + APP_NAME + " " + purposeLabel(purpose) + " code is: " + code + "\n\n"
                + "It expires in " + minutes + " minutes.\n\n"
                + "If you didn't request this, you can ignore this email. Never share this code with anyone.\n";
    }

    private static String emailHtml(String code, OtpPurpose purpose, long minutes) {
        // Only constants and the generated numeric code are interpolated, so no HTML escaping is needed.
        return "<!doctype html><html><body style=\"font-family:Arial,Helvetica,sans-serif;color:#1a1a1a\">"
                + "<p>Your " + APP_NAME + " " + purposeLabel(purpose) + " code is:</p>"
                + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:6px\">" + code + "</p>"
                + "<p>It expires in " + minutes + " minutes.</p>"
                + "<p style=\"color:#666;font-size:12px\">If you didn't request this, you can ignore this email. "
                + "Never share this code with anyone.</p>"
                + "</body></html>";
    }

    private static String purposeLabel(OtpPurpose purpose) {
        return switch (purpose) {
            case LOGIN -> "sign-in";
            case EMAIL_VERIFICATION, PHONE_VERIFICATION -> "verification";
            case PASSWORD_RESET -> "password reset";
        };
    }
}
