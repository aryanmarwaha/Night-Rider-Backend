package in.theriders.chat.core.service;

import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.model.SendMessageResult;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import java.util.UUID;

/** Message endpoints. {@code userId} is always the caller and must be an active member. */
public interface MessageService {

    /**
     * Without {@code before}/{@code after}: latest messages, newest first. With {@code before}: older messages, newest
     * first. With {@code after}: newer messages, oldest first (polling). {@code nextCursor} is a message id to pass as
     * the same parameter for the next page.
     */
    CursorPage<MessageView> list(UUID userId, UUID conversationId, UUID before, UUID after, Integer limit);

    SendMessageResult send(UUID userId, UUID conversationId, SendMessageCommand command);

    MessageView edit(UUID userId, UUID conversationId, UUID messageId, String content);

    void delete(UUID userId, UUID conversationId, UUID messageId);

    UploadTicket createImageUpload(UUID userId, UUID conversationId, String contentType, long sizeBytes);
}
