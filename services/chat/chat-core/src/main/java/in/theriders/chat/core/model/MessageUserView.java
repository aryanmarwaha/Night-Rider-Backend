package in.theriders.chat.core.model;

import java.util.UUID;

/** Sender (or SYSTEM actor) of a message. {@code displayName} is null for deactivated users. */
public record MessageUserView(UUID userId, String displayName) {
}
