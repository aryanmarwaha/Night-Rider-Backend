package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.config.ChatProperties;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.MessageImageInput;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.persistence.entity.MessageImage;
import in.theriders.chat.core.persistence.entity.MessageMetadata;
import in.theriders.chat.core.persistence.entity.MessageType;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.StoredMedia;
import in.theriders.media.api.service.MediaStorageService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * PLAIN_TEXT_WITH_IMAGES: optional caption plus 1..N images, each a confirmed upload from this conversation's
 * message-image upload URL.
 */
@Component
class ImageMessageHandler implements MessageTypeHandler {

    private final MediaStorageService media;
    private final ChatProperties properties;

    ImageMessageHandler(MediaStorageService media, ChatProperties properties) {
        this.media = media;
        this.properties = properties;
    }

    @Override
    public MessageType type() {
        return MessageType.PLAIN_TEXT_WITH_IMAGES;
    }

    @Override
    public PreparedMessage prepare(UUID conversationId, UUID senderId, SendMessageCommand command) {
        List<MessageImageInput> images = command.images();
        if (command.rideRefId() != null) {
            throw new ChatErrors.InvalidMessageMetadataException("Image messages can't reference a ride.");
        }
        if (images == null || images.isEmpty() || images.size() > properties.maxImagesPerMessage()) {
            throw new ChatErrors.InvalidMessageMetadataException(
                    "Attach between 1 and " + properties.maxImagesPerMessage() + " images.");
        }
        Set<String> seen = new HashSet<>();
        List<MessageImage> stored = images.stream()
                .map(image -> {
                    if (image == null || !seen.add(image.mediaKey())) {
                        throw new ChatErrors.InvalidMessageMetadataException("Each image must be attached once.");
                    }
                    StoredMedia confirmed = media.confirm(MediaPurpose.MESSAGE_IMAGE, conversationId, image.mediaKey());
                    return new MessageImage(confirmed.mediaKey(), image.width(), image.height(), confirmed.contentType());
                })
                .toList();
        return new PreparedMessage(normalizeEditedContent(command.content()), MessageMetadata.images(stored));
    }

    /** The caption is optional. */
    @Override
    public String normalizeEditedContent(String content) {
        return MessageTypeHandler.trimToNull(content);
    }
}
