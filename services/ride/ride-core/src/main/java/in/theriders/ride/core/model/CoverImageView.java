package in.theriders.ride.core.model;

/** The ride's first image. {@code url} is a short-lived presigned GET URL; cache by {@code mediaKey}. */
public record CoverImageView(String mediaKey, String url, Integer width, Integer height) {
}
