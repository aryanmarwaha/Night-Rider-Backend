package in.theriders.chat.core.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import in.theriders.chat.api.model.SystemEvent;
import java.util.List;
import java.util.UUID;

/** Client view of {@code messages.metadata}; only the parts for the message type are present. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MessageMetadataView(List<MessageImageView> images, UUID rideRefId, SystemEvent event, UUID actorId) {
}
