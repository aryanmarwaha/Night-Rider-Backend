package in.theriders.pushnotification.core.service.impl;

import in.theriders.pushnotification.api.model.Notification;
import in.theriders.pushnotification.api.model.NotificationChannel;
import in.theriders.pushnotification.api.model.NotificationDeliveryException;
import in.theriders.pushnotification.core.config.NotificationProperties;
import in.theriders.pushnotification.core.service.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends email through the SMTP server configured under {@code spring.mail.*}
 * (Mailpit locally, a real SMTP relay such as SES/SendGrid/Gmail in production).
 */
@Component
public class SmtpEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mailSender;
    private final NotificationProperties.EmailProperties config;

    public SmtpEmailSender(JavaMailSender mailSender,
                           NotificationProperties properties,
                           @Value("${spring.mail.host}") String smtpHost,
                           @Value("${spring.mail.port}") int smtpPort) {
        this.mailSender = mailSender;
        this.config = properties.email();
        boolean catchAll = smtpHost.equals("localhost") || smtpHost.equals("127.0.0.1") || smtpHost.equals("mailpit");
        // Host/port only: never log credentials.
        if (catchAll && smtpPort == 1025) {
            log.warn("notifications.email.smtp host={} port={} -> Mailpit catch-all: emails will NOT reach real inboxes "
                    + "(view them at http://localhost:8025). Set MAIL_HOST in .env to a real SMTP relay to deliver.",
                    smtpHost, smtpPort);
        } else {
            log.info("notifications.email.smtp host={} port={} from={}", smtpHost, smtpPort, config.from());
        }
    }

    @Override
    public void send(Notification notification) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            boolean multipart = notification.htmlBody() != null;
            MimeMessageHelper helper = new MimeMessageHelper(message, multipart, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(config.from(), config.fromName(), StandardCharsets.UTF_8.name()));
            helper.setTo(notification.recipient());
            helper.setSubject(notification.subject());
            if (multipart) {
                helper.setText(notification.textBody(), notification.htmlBody());
            } else {
                helper.setText(notification.textBody());
            }
            mailSender.send(message);
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            // Message is safe to log: it names the failure type only, never the recipient or content.
            throw new NotificationDeliveryException(
                    NotificationChannel.EMAIL, "SMTP delivery failed (" + ex.getClass().getSimpleName() + ")", ex);
        }
    }
}
