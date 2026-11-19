package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.persistence.entity.MessageType;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** PLAIN_TEXT: non-blank content, no metadata. */
@Component
class PlainTextMessageHandler implements MessageTypeHandler {

    @Override
    public MessageType type() {
        return MessageType.PLAIN_TEXT;
    }

    @Override
    public PreparedMessage prepare(UUID conversationId, UUID senderId, SendMessageCommand command) {
        if ((command.images() != null && !command.images().isEmpty()) || command.rideRefId() != null) {
            throw new ChatErrors.InvalidMessageMetadataException("PLAIN_TEXT messages carry no metadata.");
        }
        return new PreparedMessage(normalizeEditedContent(command.content()), null);
    }

    @Override
    public String normalizeEditedContent(String content) {
        String text = MessageTypeHandler.trimToNull(content);
        if (text == null) throw new ChatErrors.InvalidMessageContentException("A text message can't be empty.");
        return text;
    }
}
