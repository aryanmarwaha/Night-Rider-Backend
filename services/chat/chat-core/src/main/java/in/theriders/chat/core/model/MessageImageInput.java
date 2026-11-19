package in.theriders.chat.core.model;

/** An image the client uploaded for a message. width/height are optional hints for layout. */
public record MessageImageInput(String mediaKey, Integer width, Integer height) {
}
