package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.spi.RideReferenceResolver;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.persistence.entity.MessageMetadata;
import in.theriders.chat.core.persistence.entity.MessageType;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * RIDE: shares a ride. Only {@code rideRefId} is stored; ride details are resolved live when messages are read.
 * The sender must be able to see the ride.
 */
@Component
class RideMessageHandler implements MessageTypeHandler {

    private final ObjectProvider<RideReferenceResolver> rideResolver;

    RideMessageHandler(ObjectProvider<RideReferenceResolver> rideResolver) {
        this.rideResolver = rideResolver;
    }

    @Override
    public MessageType type() {
        return MessageType.RIDE;
    }

    @Override
    public PreparedMessage prepare(UUID conversationId, UUID senderId, SendMessageCommand command) {
        if (command.rideRefId() == null) {
            throw new ChatErrors.InvalidMessageMetadataException("RIDE messages need metadata.rideRefId.");
        }
        if (command.images() != null && !command.images().isEmpty()) {
            throw new ChatErrors.InvalidMessageMetadataException("RIDE messages can't carry images.");
        }
        RideReferenceResolver resolver = rideResolver.getIfAvailable();
        if (resolver == null) throw new ChatErrors.RideReferencesUnavailableException();
        if (resolver.resolve(command.rideRefId(), senderId).isEmpty()) {
            throw new ChatErrors.InvalidRideReferenceException();
        }
        return new PreparedMessage(normalizeEditedContent(command.content()), MessageMetadata.ride(command.rideRefId()));
    }

    /** The comment is optional. */
    @Override
    public String normalizeEditedContent(String content) {
        return MessageTypeHandler.trimToNull(content);
    }
}
