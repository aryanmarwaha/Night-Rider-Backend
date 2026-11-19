package in.theriders.chat.core.model;

import in.theriders.chat.core.persistence.entity.MessageType;
import java.util.List;
import java.util.UUID;

/**
 * A message sent by a member.
 *
 * @param images    PLAIN_TEXT_WITH_IMAGES only
 * @param rideRefId RIDE only
 */
public record SendMessageCommand(
        UUID clientMessageId,
        MessageType messageType,
        String content,
        List<MessageImageInput> images,
        UUID rideRefId,
        UUID replyToMessageId) {
}
