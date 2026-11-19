package in.theriders.chat.core.persistence.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/** An image of a PLAIN_TEXT_WITH_IMAGES message as stored in {@code messages.metadata}. width/height are nullable. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MessageImage(String mediaKey, Integer width, Integer height, String contentType) {
}
