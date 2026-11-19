package in.theriders.ride.core.model;

import java.util.UUID;

/** {@code url} is a short-lived presigned GET URL; cache by {@code mediaKey}. */
public record RideImageView(UUID id, String mediaKey, String url, Integer width, Integer height, int position) {
}
