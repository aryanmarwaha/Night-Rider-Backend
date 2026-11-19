package in.theriders.media.core.config;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * Media settings, bound from {@code theriders.media.*}.
 *
 * @param uploadUrlTtl        lifetime of presigned PUT URLs
 * @param readUrlTtl          lifetime of presigned GET URLs
 * @param maxUploadSize       largest accepted file
 * @param allowedContentTypes image types clients may upload
 */
@ConfigurationProperties(prefix = "theriders.media")
public record MediaProperties(
        @DefaultValue S3Properties s3,
        @DefaultValue("10m") Duration uploadUrlTtl,
        @DefaultValue("1h") Duration readUrlTtl,
        @DefaultValue("10MB") DataSize maxUploadSize,
        @DefaultValue({"image/jpeg", "image/png", "image/webp"}) List<String> allowedContentTypes) {

    /**
     * @param endpoint              S3 API endpoint the backend talks to (MinIO locally: http://localhost:9000)
     * @param publicEndpoint        endpoint put into presigned URLs, i.e. the address the app can reach
     *                              (Android emulator: http://10.0.2.2:9000). Defaults to {@code endpoint}.
     * @param region                signing region (MinIO accepts any; us-east-1 by convention)
     * @param bucket                private bucket holding all media
     * @param accessKey             access key id (secret; from the environment only)
     * @param secretKey             secret access key (secret; from the environment only)
     * @param createBucketIfMissing create the bucket on startup (local MinIO only; keep false in production)
     */
    public record S3Properties(
            @DefaultValue("http://localhost:9000") URI endpoint,
            URI publicEndpoint,
            @DefaultValue("us-east-1") String region,
            @DefaultValue("theriders-media") String bucket,
            String accessKey,
            String secretKey,
            @DefaultValue("false") boolean createBucketIfMissing) {

        public URI effectivePublicEndpoint() {
            return publicEndpoint != null ? publicEndpoint : endpoint;
        }
    }
}
