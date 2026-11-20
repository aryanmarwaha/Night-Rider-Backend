package in.theriders.pushnotification.core.config;

import in.theriders.pushnotification.core.service.PushSender;
import in.theriders.pushnotification.core.service.impl.DisabledPushSender;
import in.theriders.pushnotification.core.service.impl.FcmPushSender;
import java.io.IOException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationConfig {

    private static final Logger log = LoggerFactory.getLogger(NotificationConfig.class);

    /** FCM when configured, otherwise a sender that drops pushes. A broken credentials file fails startup loudly. */
    @Bean
    PushSender pushSender(NotificationProperties properties) throws IOException {
        NotificationProperties.PushProperties push = properties.push();
        if (!push.enabled()) {
            log.info("push.disabled reason=not_configured");
            return new DisabledPushSender();
        }
        log.info("push.enabled provider=fcm");
        return new FcmPushSender(Path.of(push.fcmCredentialsFile()), push.fcmProjectId());
    }
}
