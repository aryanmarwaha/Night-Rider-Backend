package in.theriders.media.core.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * S3 clients for any S3-compatible store (MinIO locally). Path-style addressing works with MinIO and AWS alike.
 * The presigner signs URLs for the public endpoint, because the signature covers the host the app connects to.
 */
@Configuration
@EnableConfigurationProperties(MediaProperties.class)
public class MediaConfig {

    @Bean
    public S3Client mediaS3Client(MediaProperties properties) {
        MediaProperties.S3Properties s3 = properties.s3();
        return S3Client.builder()
                .endpointOverride(s3.endpoint())
                .region(Region.of(s3.region()))
                .credentialsProvider(credentials(s3))
                .forcePathStyle(true)
                .build();
    }

    @Bean
    public S3Presigner mediaS3Presigner(MediaProperties properties) {
        MediaProperties.S3Properties s3 = properties.s3();
        return S3Presigner.builder()
                .endpointOverride(s3.effectivePublicEndpoint())
                .region(Region.of(s3.region()))
                .credentialsProvider(credentials(s3))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    private static StaticCredentialsProvider credentials(MediaProperties.S3Properties s3) {
        if (isBlank(s3.accessKey()) || isBlank(s3.secretKey())) {
            throw new IllegalStateException(
                    "Media storage credentials are missing: set THERIDERS_MEDIA_S3_ACCESS_KEY and THERIDERS_MEDIA_S3_SECRET_KEY");
        }
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(s3.accessKey(), s3.secretKey()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
