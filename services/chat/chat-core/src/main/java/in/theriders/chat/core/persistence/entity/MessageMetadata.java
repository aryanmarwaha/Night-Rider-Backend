package in.theriders.chat.core.persistence.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import in.theriders.chat.api.model.SystemEvent;
import java.util.List;
import java.util.UUID;

/**
 * Shape of {@code messages.metadata} (jsonb). Only the parts relevant to the message type are set:
 * PLAIN_TEXT_WITH_IMAGES → {@code images}; RIDE → {@code rideRefId}; SYSTEM → {@code event}, {@code actorId},
 * optionally {@code rideRefId}. {@code schemaVersion} allows evolving the shape without a migration.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record MessageMetadata(
        int schemaVersion,
        List<MessageImage> images,
        UUID rideRefId,
        SystemEvent event,
        UUID actorId) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static MessageMetadata images(List<MessageImage> images) {
        return new MessageMetadata(CURRENT_SCHEMA_VERSION, List.copyOf(images), null, null, null);
    }

    public static MessageMetadata ride(UUID rideRefId) {
        return new MessageMetadata(CURRENT_SCHEMA_VERSION, null, rideRefId, null, null);
    }

    public static MessageMetadata system(SystemEvent event, UUID actorId, UUID rideRefId) {
        return new MessageMetadata(CURRENT_SCHEMA_VERSION, null, rideRefId, event, actorId);
    }
}
