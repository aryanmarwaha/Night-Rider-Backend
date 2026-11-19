package in.theriders.chat.api.model;

import java.util.UUID;

/** Minimal view of a conversation for other modules. {@code active} is false once the conversation is archived. */
public record ConversationSummary(UUID id, String title, boolean active) {
}
