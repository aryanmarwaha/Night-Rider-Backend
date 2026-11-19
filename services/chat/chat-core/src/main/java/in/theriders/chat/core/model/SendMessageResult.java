package in.theriders.chat.core.model;

/** {@code created} is false when the same {@code clientMessageId} was already sent (idempotent retry). */
public record SendMessageResult(MessageView message, boolean created) {
}
