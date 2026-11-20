package in.theriders.pullnotification.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code theriders.pull-notifications.*} (config/pull-notification.properties). */
@ConfigurationProperties(prefix = "theriders.pull-notifications")
public record PullNotificationProperties(
        String defaultLocale,
        int defaultPageSize,
        int maxPageSize,
        String cleanupCron) {

    public PullNotificationProperties {
        if (defaultLocale == null || defaultLocale.isBlank()) defaultLocale = "en";
        if (defaultPageSize <= 0) defaultPageSize = 20;
        if (maxPageSize <= 0) maxPageSize = 50;
    }
}
