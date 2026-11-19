package in.theriders.media.api.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

/** Client-facing errors of the media service (public, because other modules' endpoints surface them). */
public final class MediaErrors {

    private MediaErrors() {
    }

    public static class UnsupportedMediaTypeException extends ApiException {
        public UnsupportedMediaTypeException() {
            super(HttpStatus.BAD_REQUEST, "UNSUPPORTED_MEDIA_TYPE", "Only JPEG, PNG and WebP images can be uploaded.");
        }
    }

    public static class MediaTooLargeException extends ApiException {
        public MediaTooLargeException() {
            super(HttpStatus.BAD_REQUEST, "MEDIA_TOO_LARGE", "The file is too large.");
        }
    }

    public static class InvalidMediaKeyException extends ApiException {
        public InvalidMediaKeyException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_MEDIA_KEY", "The media key does not belong to this resource.");
        }
    }

    public static class MediaNotFoundException extends ApiException {
        public MediaNotFoundException() {
            super(HttpStatus.BAD_REQUEST, "MEDIA_NOT_FOUND", "The file was not uploaded or has expired. Upload it again.");
        }
    }

    public static class MediaStorageUnavailableException extends ApiException {
        public MediaStorageUnavailableException() {
            super(HttpStatus.SERVICE_UNAVAILABLE, "MEDIA_STORAGE_UNAVAILABLE", "File storage is temporarily unavailable.");
        }
    }
}
