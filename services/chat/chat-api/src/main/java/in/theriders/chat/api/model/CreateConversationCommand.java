package in.theriders.chat.api.model;

import java.util.UUID;

/**
 * Creates a GROUP conversation owned by {@code creatorId} (who becomes its OWNER and only member).
 *
 * @param description nullable
 */
public record CreateConversationCommand(UUID creatorId, String title, String description) {
}
