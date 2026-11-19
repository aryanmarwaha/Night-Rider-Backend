package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.persistence.entity.MessageMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** (De)serialises {@code messages.metadata} with the application's Jackson 3 mapper. */
@Component
class MessageMetadataCodec {

    private static final Logger log = LoggerFactory.getLogger(MessageMetadataCodec.class);

    private final ObjectMapper objectMapper;

    MessageMetadataCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    String encode(MessageMetadata metadata) {
        return metadata == null ? null : objectMapper.writeValueAsString(metadata);
    }

    /** Unreadable metadata is logged and treated as absent rather than failing the whole page. */
    MessageMetadata decode(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, MessageMetadata.class);
        } catch (JacksonException ex) {
            log.warn("chat.metadata_unreadable reason={}", ex.getClass().getSimpleName());
            return null;
        }
    }
}
