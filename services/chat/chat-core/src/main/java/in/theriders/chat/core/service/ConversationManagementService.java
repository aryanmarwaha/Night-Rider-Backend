package in.theriders.chat.core.service;

import in.theriders.chat.core.model.ConversationView;
import in.theriders.chat.core.model.NewConversationCommand;
import in.theriders.chat.core.model.UpdateConversationCommand;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import java.util.UUID;

/** Conversation endpoints. Every method checks that {@code userId} is an active member (404 otherwise). */
public interface ConversationManagementService {

    ConversationView create(UUID userId, NewConversationCommand command);

    ConversationView get(UUID userId, UUID conversationId);

    /** The user's active conversations, most recent activity first. */
    /** {@code adminOnly}: only group chats where the user is OWNER or ADMIN. */
    CursorPage<ConversationView> inbox(UUID userId, boolean adminOnly, String cursor, Integer limit);

    ConversationView update(UUID userId, UUID conversationId, UpdateConversationCommand command);

    ConversationView removeDisplayPicture(UUID userId, UUID conversationId);

    UploadTicket createDisplayPictureUpload(UUID userId, UUID conversationId, String contentType, long sizeBytes);

    /** Owner only. The conversation becomes read-only. */
    void archive(UUID userId, UUID conversationId);

    ConversationView pin(UUID userId, UUID conversationId, UUID messageId);

    ConversationView unpin(UUID userId, UUID conversationId, UUID messageId);
}
