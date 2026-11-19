package in.theriders.media.api.service;

import in.theriders.media.api.model.MediaErrors;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.StoredMedia;
import in.theriders.media.api.model.UploadTicket;
import java.util.UUID;

/**
 * Public API of the media service: S3-compatible object storage for images. Bytes never pass through the backend:
 * clients upload with a presigned PUT and download with presigned GET URLs.
 */
public interface MediaStorageService {

    /**
     * Creates a presigned upload for a new object under {@code purpose}'s prefix for {@code ownerRef}.
     *
     * @throws MediaErrors.UnsupportedMediaTypeException if the content type is not an allowed image type
     * @throws MediaErrors.MediaTooLargeException        if {@code sizeBytes} is above the limit
     */
    UploadTicket createUpload(MediaPurpose purpose, UUID ownerRef, String contentType, long sizeBytes);

    /**
     * Checks that {@code mediaKey} belongs to {@code purpose}/{@code ownerRef} and that the client actually uploaded
     * it (allowed type, within the size limit).
     *
     * @throws MediaErrors.InvalidMediaKeyException if the key is not under the expected prefix
     * @throws MediaErrors.MediaNotFoundException   if nothing was uploaded under the key
     */
    StoredMedia confirm(MediaPurpose purpose, UUID ownerRef, String mediaKey);

    /** Short-lived presigned GET URL. Clients should cache images by media key, not by URL. Null for a null key. */
    String readUrl(String mediaKey);

    /**
     * Deletes the object once the surrounding transaction commits (immediately if there is none). Failures are only
     * logged: an orphaned object is harmless, a failed request because of it is not.
     */
    void deleteAfterCommit(String mediaKey);
}
