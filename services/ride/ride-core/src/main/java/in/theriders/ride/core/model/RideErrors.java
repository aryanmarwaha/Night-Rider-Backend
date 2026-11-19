package in.theriders.ride.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

/** Client-facing errors of the ride module. Each has a stable {@code code}. */
public final class RideErrors {

    private RideErrors() {
    }

    public static class RideNotFoundException extends ApiException {
        public RideNotFoundException() {
            super(HttpStatus.NOT_FOUND, "RIDE_NOT_FOUND", "Ride not found.");
        }
    }

    public static class NotRideOrganizerException extends ApiException {
        public NotRideOrganizerException() {
            super(HttpStatus.FORBIDDEN, "NOT_RIDE_ORGANIZER", "Only the ride's organizer can do this.");
        }
    }

    public static class RideInvalidStateException extends ApiException {
        public RideInvalidStateException(String message) {
            super(HttpStatus.CONFLICT, "RIDE_INVALID_STATE", message);
        }
    }

    public static class RideStartTooEarlyException extends ApiException {
        public RideStartTooEarlyException() {
            super(HttpStatus.CONFLICT, "RIDE_START_TOO_EARLY", "It's too early to start this ride.");
        }
    }

    public static class RideFullException extends ApiException {
        public RideFullException() {
            super(HttpStatus.CONFLICT, "RIDE_FULL", "This ride is full.");
        }
    }

    public static class InvalidRideException extends ApiException {
        public InvalidRideException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_RIDE", message);
        }
    }

    public static class InvalidRouteException extends ApiException {
        public InvalidRouteException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_ROUTE", message);
        }
    }

    public static class RideImageLimitReachedException extends ApiException {
        public RideImageLimitReachedException() {
            super(HttpStatus.CONFLICT, "RIDE_IMAGE_LIMIT_REACHED", "Remove an image before adding another.");
        }
    }

    public static class RideImageNotFoundException extends ApiException {
        public RideImageNotFoundException() {
            super(HttpStatus.NOT_FOUND, "RIDE_IMAGE_NOT_FOUND", "Image not found.");
        }
    }

    public static class InvalidImageOrderException extends ApiException {
        public InvalidImageOrderException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_ORDER", "List every image of the ride exactly once.");
        }
    }

    public static class OrganizerCannotLeaveException extends ApiException {
        public OrganizerCannotLeaveException() {
            super(HttpStatus.CONFLICT, "ORGANIZER_CANNOT_LEAVE", "The organizer can't leave. Cancel or complete the ride instead.");
        }
    }

    public static class ParticipantRemovedException extends ApiException {
        public ParticipantRemovedException() {
            super(HttpStatus.FORBIDDEN, "RIDE_PARTICIPANT_REMOVED", "You were removed from this ride by the organizer.");
        }
    }

    public static class ParticipantNotFoundException extends ApiException {
        public ParticipantNotFoundException() {
            super(HttpStatus.NOT_FOUND, "PARTICIPANT_NOT_FOUND", "This user hasn't joined or requested to join the ride.");
        }
    }

    public static class ParticipantNotPendingException extends ApiException {
        public ParticipantNotPendingException() {
            super(HttpStatus.CONFLICT, "PARTICIPANT_NOT_PENDING", "There is no pending join request from this user.");
        }
    }

    public static class ConversationNotFoundException extends ApiException {
        public ConversationNotFoundException() {
            super(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Conversation not found.");
        }
    }

    public static class NotConversationAdminException extends ApiException {
        public NotConversationAdminException() {
            super(HttpStatus.FORBIDDEN, "NOT_CONVERSATION_ADMIN", "Only the conversation's owner or admins can attach it to a ride.");
        }
    }

    public static class ConversationArchivedException extends ApiException {
        public ConversationArchivedException() {
            super(HttpStatus.CONFLICT, "CONVERSATION_ARCHIVED", "This conversation is archived.");
        }
    }

    public static class InvalidConversationLinkException extends ApiException {
        public InvalidConversationLinkException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_CONVERSATION_LINK", message);
        }
    }

    /** A public endpoint was used in a way that needs a logged-in user (e.g. filtering by a chat). */
    public static class LoginRequiredException extends ApiException {
        public LoginRequiredException() {
            super(HttpStatus.UNAUTHORIZED, "LOGIN_REQUIRED", "Sign in to do this.");
        }
    }

    public static class InvalidSearchException extends ApiException {
        public InvalidSearchException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", message);
        }
    }
}
