package in.theriders.chat.core.model;

/** An image on a message. {@code url} is a short-lived presigned GET URL; cache by {@code mediaKey}. */
public record MessageImageView(String mediaKey, String url, Integer width, Integer height, String contentType) {
}
