package in.theriders.media.core.service.impl;

import in.theriders.media.api.model.MediaErrors;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.StoredMedia;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.media.core.config.MediaProperties;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Service
public class MediaStorageServiceImpl implements MediaStorageService {

    private static final Logger log = LoggerFactory.getLogger(MediaStorageServiceImpl.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final S3Client s3;
    private final S3Presigner presigner;
    private final MediaProperties properties;
    private final Clock clock;

    public MediaStorageServiceImpl(S3Client s3, S3Presigner presigner, MediaProperties properties, Clock clock) {
        this.s3 = s3;
        this.presigner = presigner;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public UploadTicket createUpload(MediaPurpose purpose, UUID ownerRef, String contentType, long sizeBytes) {
        String type = normalizeContentType(contentType);
        if (type == null || !isAllowed(type)) throw new MediaErrors.UnsupportedMediaTypeException();
        if (sizeBytes <= 0 || sizeBytes > properties.maxUploadSize().toBytes()) throw new MediaErrors.MediaTooLargeException();

        String key = purpose.keyPrefix(ownerRef) + UUID.randomUUID() + "." + EXTENSIONS.getOrDefault(type, "bin");
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(bucket())
                .key(key)
                .contentType(type)
                .contentLength(sizeBytes)
                .build();
        try {
            PresignedPutObjectRequest presigned = presigner.presignPutObject(PutObjectPresignRequest.builder()
                    .signatureDuration(properties.uploadUrlTtl())
                    .putObjectRequest(put)
                    .build());
            return new UploadTicket(key, presigned.url().toString(), "PUT", clientHeaders(presigned.signedHeaders()),
                    clock.instant().plus(properties.uploadUrlTtl()));
        } catch (SdkException ex) {
            log.warn("media.presign_failed purpose={} reason={}", purpose, ex.getClass().getSimpleName());
            throw new MediaErrors.MediaStorageUnavailableException();
        }
    }

    @Override
    public StoredMedia confirm(MediaPurpose purpose, UUID ownerRef, String mediaKey) {
        if (mediaKey == null || !mediaKey.startsWith(purpose.keyPrefix(ownerRef)) || mediaKey.contains("..")) {
            throw new MediaErrors.InvalidMediaKeyException();
        }
        HeadObjectResponse head;
        try {
            head = s3.headObject(HeadObjectRequest.builder().bucket(bucket()).key(mediaKey).build());
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) throw new MediaErrors.MediaNotFoundException();
            log.warn("media.head_failed status={}", ex.statusCode());
            throw new MediaErrors.MediaStorageUnavailableException();
        } catch (SdkException ex) {
            log.warn("media.head_failed reason={}", ex.getClass().getSimpleName());
            throw new MediaErrors.MediaStorageUnavailableException();
        }
        String type = normalizeContentType(head.contentType());
        long size = head.contentLength() != null ? head.contentLength() : 0L;
        if (type == null || !isAllowed(type)) throw new MediaErrors.UnsupportedMediaTypeException();
        if (size > properties.maxUploadSize().toBytes()) throw new MediaErrors.MediaTooLargeException();
        return new StoredMedia(mediaKey, type, size);
    }

    @Override
    public String readUrl(String mediaKey) {
        if (mediaKey == null) return null;
        try {
            return presigner.presignGetObject(GetObjectPresignRequest.builder()
                            .signatureDuration(properties.readUrlTtl())
                            .getObjectRequest(GetObjectRequest.builder().bucket(bucket()).key(mediaKey).build())
                            .build())
                    .url()
                    .toString();
        } catch (SdkException ex) {
            // Presigning is local; a failure here is a configuration problem. Don't fail the whole response for one image.
            log.warn("media.presign_get_failed reason={}", ex.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    public void deleteAfterCommit(String mediaKey) {
        if (mediaKey == null) return;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteQuietly(mediaKey);
                }
            });
        } else {
            deleteQuietly(mediaKey);
        }
    }

    /** Local MinIO convenience only ({@code theriders.media.s3.create-bucket-if-missing=true}). */
    @EventListener(ApplicationReadyEvent.class)
    public void createBucketIfMissing() {
        if (!properties.s3().createBucketIfMissing()) return;
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(bucket()).build());
        } catch (S3Exception ex) {
            if (ex.statusCode() != 404) {
                log.warn("media.bucket_check_failed status={}", ex.statusCode());
                return;
            }
            try {
                s3.createBucket(CreateBucketRequest.builder().bucket(bucket()).build());
                log.info("media.bucket_created bucket={}", bucket());
            } catch (SdkException createFailure) {
                log.warn("media.bucket_create_failed reason={}", createFailure.getClass().getSimpleName());
            }
        } catch (SdkException ex) {
            log.warn("media.storage_unreachable reason={} (uploads will fail until it is up)", ex.getClass().getSimpleName());
        }
    }

    private void deleteQuietly(String mediaKey) {
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket()).key(mediaKey).build());
        } catch (SdkException ex) {
            log.warn("media.delete_failed reason={}", ex.getClass().getSimpleName());
        }
    }

    private boolean isAllowed(String contentType) {
        return properties.allowedContentTypes().stream().anyMatch(allowed -> allowed.equalsIgnoreCase(contentType));
    }

    private String bucket() {
        return properties.s3().bucket();
    }

    private static String normalizeContentType(String contentType) {
        if (contentType == null) return null;
        String base = contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        return base.isEmpty() ? null : base;
    }

    /** Headers the client must send with the PUT. {@code host} is set by the HTTP client from the URL. */
    private static Map<String, String> clientHeaders(Map<String, List<String>> signedHeaders) {
        Map<String, String> headers = new LinkedHashMap<>();
        signedHeaders.forEach((name, values) -> {
            if (!name.equalsIgnoreCase("host")) headers.put(name, String.join(",", values));
        });
        return headers;
    }
}
