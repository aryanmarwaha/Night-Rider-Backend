package in.theriders.chat.core.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Envelope of every event pushed on {@code /user/queue/chat}.
 *
 * @param type {@code message.created|message.updated|message.deleted|conversation.updated|conversation.added|
 *             conversation.removed|member.changed|read.updated|typing}
 */
public record ChatSocketEvent(String type, UUID conversationId, Instant at, Object payload) {
}
