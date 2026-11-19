package in.theriders.chat.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Chat limits, bound from {@code theriders.chat.*}.
 *
 * @param maxMembers           active members per conversation
 * @param maxPinnedMessages    pinned messages per conversation
 * @param maxImagesPerMessage  images on one PLAIN_TEXT_WITH_IMAGES message
 * @param defaultPageSize      page size when the client sends no {@code limit}
 * @param maxPageSize          largest allowed {@code limit}
 */
@ConfigurationProperties(prefix = "theriders.chat")
public record ChatProperties(
        @DefaultValue("500") int maxMembers,
        @DefaultValue("10") int maxPinnedMessages,
        @DefaultValue("10") int maxImagesPerMessage,
        @DefaultValue("50") int defaultPageSize,
        @DefaultValue("100") int maxPageSize) {
}
