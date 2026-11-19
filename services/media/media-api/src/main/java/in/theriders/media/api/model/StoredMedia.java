package in.theriders.media.api.model;

/** A confirmed object in storage. */
public record StoredMedia(String mediaKey, String contentType, long sizeBytes) {
}
