package in.theriders.chat.core.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.theriders.chat.api.spi.RideReference;
import in.theriders.chat.core.persistence.entity.MessageType;
import java.time.Instant;
import java.util.UUID;

/**
 * A message as returned to clients.
 *
 * @param senderId  null for SYSTEM messages
 * @param content   null when deleted (and for SYSTEM messages)
 * @param metadata  null when deleted or for PLAIN_TEXT
 * @param ride      live ride details for {@code metadata.rideRefId}; null if there is none, it's gone, or it can't be shown
 * @param sender    who sent it (null for SYSTEM messages)
 * @param actor     who triggered a SYSTEM message (null otherwise)
 */
public record MessageView(
        UUID id,
        UUID conversationId,
        UUID senderId,
        MessageUserView sender,
        MessageType messageType,
        String content,
        MessageMetadataView metadata,
        RideReference ride,
        UUID replyToMessageId,
        UUID clientMessageId,
        Instant createdAt,
        Instant editedAt,
        @JsonProperty("isDeleted") boolean isDeleted,
        MessageUserView actor) {
}
