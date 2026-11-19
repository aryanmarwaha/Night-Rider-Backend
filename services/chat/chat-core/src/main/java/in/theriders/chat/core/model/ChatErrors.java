package in.theriders.chat.core.model;

import in.theriders.platform.common.ApiException;
import org.springframework.http.HttpStatus;

/** Client-facing errors of the chat service. Each has a stable {@code code}. */
public final class ChatErrors {

    private ChatErrors() {
    }

    /** Also returned to non-members, so the existence of a conversation is never leaked. */
    public static class ConversationNotFoundException extends ApiException {
        public ConversationNotFoundException() {
            super(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Conversation not found.");
        }
    }

    public static class ConversationArchivedException extends ApiException {
        public ConversationArchivedException() {
            super(HttpStatus.CONFLICT, "CONVERSATION_ARCHIVED", "This conversation is archived and read-only.");
        }
    }

    public static class NotConversationAdminException extends ApiException {
        public NotConversationAdminException() {
            super(HttpStatus.FORBIDDEN, "NOT_CONVERSATION_ADMIN", "Only the conversation's owner or admins can do this.");
        }
    }

    public static class NotConversationOwnerException extends ApiException {
        public NotConversationOwnerException() {
            super(HttpStatus.FORBIDDEN, "NOT_CONVERSATION_OWNER", "Only the conversation's owner can do this.");
        }
    }

    public static class MemberNotFoundException extends ApiException {
        public MemberNotFoundException() {
            super(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "This user is not a member of the conversation.");
        }
    }

    public static class InvalidMembersException extends ApiException {
        public InvalidMembersException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_MEMBERS", "One or more users don't exist or are inactive.");
        }
    }

    public static class MemberLimitReachedException extends ApiException {
        public MemberLimitReachedException() {
            super(HttpStatus.CONFLICT, "MEMBER_LIMIT_REACHED", "This conversation has reached its member limit.");
        }
    }

    public static class InvalidMemberOperationException extends ApiException {
        public InvalidMemberOperationException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_MEMBER_OPERATION", message);
        }
    }

    public static class MessageNotFoundException extends ApiException {
        public MessageNotFoundException() {
            super(HttpStatus.NOT_FOUND, "MESSAGE_NOT_FOUND", "Message not found.");
        }
    }

    public static class PinLimitReachedException extends ApiException {
        public PinLimitReachedException() {
            super(HttpStatus.CONFLICT, "PIN_LIMIT_REACHED", "Unpin a message before pinning another.");
        }
    }

    public static class MessageNotEditableException extends ApiException {
        public MessageNotEditableException() {
            super(HttpStatus.FORBIDDEN, "MESSAGE_NOT_EDITABLE", "You can only edit your own, non-deleted messages.");
        }
    }

    public static class MessageDeleteForbiddenException extends ApiException {
        public MessageDeleteForbiddenException() {
            super(HttpStatus.FORBIDDEN, "MESSAGE_DELETE_FORBIDDEN", "You can't delete this message.");
        }
    }

    public static class MessageTypeNotAllowedException extends ApiException {
        public MessageTypeNotAllowedException() {
            super(HttpStatus.BAD_REQUEST, "MESSAGE_TYPE_NOT_ALLOWED", "This message type can't be sent by clients.");
        }
    }

    public static class InvalidMessageContentException extends ApiException {
        public InvalidMessageContentException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE_CONTENT", message);
        }
    }

    public static class InvalidMessageMetadataException extends ApiException {
        public InvalidMessageMetadataException(String message) {
            super(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE_METADATA", message);
        }
    }

    public static class InvalidRideReferenceException extends ApiException {
        public InvalidRideReferenceException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_RIDE_REFERENCE", "The ride doesn't exist or you can't see it.");
        }
    }

    public static class RideReferencesUnavailableException extends ApiException {
        public RideReferencesUnavailableException() {
            super(HttpStatus.SERVICE_UNAVAILABLE, "RIDE_REFERENCES_UNAVAILABLE", "Rides can't be shared right now.");
        }
    }

    public static class InvalidReplyTargetException extends ApiException {
        public InvalidReplyTargetException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_REPLY_TARGET", "The message you replied to isn't in this conversation.");
        }
    }

    public static class InvalidPaginationException extends ApiException {
        public InvalidPaginationException() {
            super(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Use either 'before' or 'after', not both.");
        }
    }
}
