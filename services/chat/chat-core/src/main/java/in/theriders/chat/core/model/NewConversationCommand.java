package in.theriders.chat.core.model;

import java.util.Set;
import java.util.UUID;

/** Creates a GROUP conversation from the API. {@code description} and {@code memberIds} are optional. */
public record NewConversationCommand(String title, String description, Set<UUID> memberIds) {
}
