package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.api.model.SystemMessageCommand;
import in.theriders.chat.api.service.SystemMessageService;
import in.theriders.chat.core.config.ChatProperties;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.ConversationChangedEvent;
import in.theriders.chat.core.model.MessageChangeKind;
import in.theriders.chat.core.model.MessageChangedEvent;
import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.model.SendMessageResult;
import in.theriders.chat.core.persistence.entity.ConversationEntity;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.entity.MessageEntity;
import in.theriders.chat.core.persistence.entity.MessageMetadata;
import in.theriders.chat.core.persistence.entity.MessageType;
import in.theriders.chat.core.persistence.repository.ConversationRepository;
import in.theriders.chat.core.persistence.repository.MessageRepository;
import in.theriders.chat.core.service.MessageService;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageServiceImpl implements MessageService, SystemMessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageServiceImpl.class);

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final ChatAccess access;
    private final MessageViewAssembler views;
    private final MessageMetadataCodec codec;
    private final Map<MessageType, MessageTypeHandler> handlers;
    private final MediaStorageService media;
    private final ChatProperties properties;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public MessageServiceImpl(ConversationRepository conversations,
                              MessageRepository messages,
                              ChatAccess access,
                              MessageViewAssembler views,
                              MessageMetadataCodec codec,
                              List<MessageTypeHandler> handlers,
                              MediaStorageService media,
                              ChatProperties properties,
                              Clock clock,
                              ApplicationEventPublisher events) {
        this.conversations = conversations;
        this.messages = messages;
        this.access = access;
        this.views = views;
        this.codec = codec;
        this.handlers = new EnumMap<>(MessageType.class);
        handlers.forEach(handler -> this.handlers.put(handler.type(), handler));
        this.media = media;
        this.properties = properties;
        this.clock = clock;
        this.events = events;
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<MessageView> list(UUID userId, UUID conversationId, UUID before, UUID after, Integer limit) {
        if (before != null && after != null) throw new ChatErrors.InvalidPaginationException();
        access.requireMember(conversationId, userId);
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        List<MessageEntity> rows;
        if (after != null) rows = messages.findAfter(conversationId, after, size + 1);
        else if (before != null) rows = messages.findBefore(conversationId, before, size + 1);
        else rows = messages.findLatest(conversationId, size + 1);
        CursorPage<MessageEntity> page = CursorPage.of(rows, size, row -> row.getId().toString());
        return new CursorPage<>(views.toViews(page.items(), userId), page.nextCursor());
    }

    @Override
    @Transactional
    public SendMessageResult send(UUID userId, UUID conversationId, SendMessageCommand command) {
        ConversationMemberEntity me = access.requireMemberOfActiveConversation(conversationId, userId);
        MessageTypeHandler handler = handlers.get(command.messageType());
        if (handler == null) throw new ChatErrors.MessageTypeNotAllowedException();

        Optional<MessageEntity> duplicate = messages.findByClientMessageId(conversationId, userId, command.clientMessageId());
        if (duplicate.isPresent()) return new SendMessageResult(views.toView(duplicate.get(), userId), false);

        if (command.replyToMessageId() != null
                && messages.findInConversation(conversationId, command.replyToMessageId()).isEmpty()) {
            throw new ChatErrors.InvalidReplyTargetException();
        }
        PreparedMessage prepared = handler.prepare(conversationId, userId, command);

        Instant now = clock.instant();
        MessageEntity message = messages.save(new MessageEntity(
                TimeOrderedIds.newId(), me.getConversation(), userId, command.messageType(), prepared.content(),
                codec.encode(prepared.metadata()), command.replyToMessageId(), command.clientMessageId(), now));
        conversations.recordLastMessage(conversationId, message.getId(), now);

        // Your own message is read by definition.
        me.setLastReadMessageId(message.getId());
        me.setLastReadAt(now);
        events.publishEvent(new MessageChangedEvent(conversationId, message.getId(), MessageChangeKind.CREATED));
        return new SendMessageResult(views.toView(message, userId), true);
    }

    @Override
    @Transactional
    public MessageView edit(UUID userId, UUID conversationId, UUID messageId, String content) {
        access.requireMemberOfActiveConversation(conversationId, userId);
        MessageEntity message = requireMessage(conversationId, messageId);
        MessageTypeHandler handler = handlers.get(message.getMessageType());
        if (handler == null || message.isDeleted() || !userId.equals(message.getSenderId())) {
            throw new ChatErrors.MessageNotEditableException();
        }
        message.setContent(handler.normalizeEditedContent(content));
        message.setEditedAt(clock.instant());
        events.publishEvent(new MessageChangedEvent(conversationId, messageId, MessageChangeKind.UPDATED));
        return views.toView(message, userId);
    }

    @Override
    @Transactional
    public void delete(UUID userId, UUID conversationId, UUID messageId) {
        ConversationMemberEntity me = access.requireMemberOfActiveConversation(conversationId, userId);
        MessageEntity message = requireMessage(conversationId, messageId);
        if (message.isDeleted()) return;
        boolean moderator = me.getRole().atLeast(ConversationRole.ADMIN);
        boolean own = userId.equals(message.getSenderId());
        if (!own && !moderator) throw new ChatErrors.MessageDeleteForbiddenException();

        message.setDeletedAt(clock.instant());
        ConversationEntity conversation = me.getConversation();
        boolean unpinned = conversation.getPinnedMessages().removeIf(pin -> pin.getMessageId().equals(messageId));
        events.publishEvent(new MessageChangedEvent(conversationId, messageId, MessageChangeKind.DELETED));
        if (unpinned) events.publishEvent(new ConversationChangedEvent(conversationId));
    }

    @Override
    @Transactional(readOnly = true)
    public UploadTicket createImageUpload(UUID userId, UUID conversationId, String contentType, long sizeBytes) {
        access.requireMemberOfActiveConversation(conversationId, userId);
        return media.createUpload(MediaPurpose.MESSAGE_IMAGE, conversationId, contentType, sizeBytes);
    }

    // ---------------------------------------------------------------- SystemMessageService

    @Override
    @Transactional
    public void post(SystemMessageCommand command) {
        ConversationEntity conversation = conversations.findById(command.conversationId())
                .orElseThrow(ChatErrors.ConversationNotFoundException::new);
        if (!conversation.isActive()) {
            log.info("chat.system_message_skipped conversationId={} reason=archived", conversation.getId());
            return;
        }
        Instant now = clock.instant();
        MessageMetadata metadata = MessageMetadata.system(command.event(), command.actorId(), command.rideRefId());
        MessageEntity message = messages.save(new MessageEntity(
                TimeOrderedIds.newId(), conversation, null, MessageType.SYSTEM, null,
                codec.encode(metadata), null, null, now));
        conversations.recordLastMessage(conversation.getId(), message.getId(), now);
        events.publishEvent(new MessageChangedEvent(conversation.getId(), message.getId(), MessageChangeKind.CREATED));
        log.info("chat.system_message conversationId={} event={}", conversation.getId(), command.event());
    }

    private MessageEntity requireMessage(UUID conversationId, UUID messageId) {
        return messages.findInConversation(conversationId, messageId)
                .orElseThrow(ChatErrors.MessageNotFoundException::new);
    }
}
