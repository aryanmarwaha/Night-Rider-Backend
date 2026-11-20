package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.api.model.ConversationSummary;
import in.theriders.chat.api.model.CreateConversationCommand;
import in.theriders.chat.api.service.ConversationService;
import in.theriders.chat.core.config.ChatProperties;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.ConversationChangedEvent;
import in.theriders.chat.core.model.ConversationView;
import in.theriders.chat.core.model.MembersChangedEvent;
import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.model.NewConversationCommand;
import in.theriders.chat.core.model.UpdateConversationCommand;
import in.theriders.chat.core.persistence.entity.ConversationEntity;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.entity.ConversationStatus;
import in.theriders.chat.core.persistence.entity.ConversationType;
import in.theriders.chat.core.persistence.entity.MemberStatus;
import in.theriders.chat.core.persistence.entity.MessageEntity;
import in.theriders.chat.core.persistence.entity.PinnedMessage;
import in.theriders.chat.core.persistence.repository.ConversationCount;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import in.theriders.chat.core.persistence.repository.ConversationRepository;
import in.theriders.chat.core.persistence.repository.MessageRepository;
import in.theriders.chat.core.service.ConversationManagementService;
import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.user.api.service.UserLookupService;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationServiceImpl implements ConversationService, ConversationManagementService {

    private static final Logger log = LoggerFactory.getLogger(ConversationServiceImpl.class);

    private final ConversationRepository conversations;
    private final ConversationMemberRepository members;
    private final MessageRepository messages;
    private final ChatAccess access;
    private final MessageViewAssembler messageViews;
    private final MediaStorageService media;
    private final UserLookupService users;
    private final ChatProperties properties;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public ConversationServiceImpl(ConversationRepository conversations,
                                   ConversationMemberRepository members,
                                   MessageRepository messages,
                                   ChatAccess access,
                                   MessageViewAssembler messageViews,
                                   MediaStorageService media,
                                   UserLookupService users,
                                   ChatProperties properties,
                                   Clock clock,
                                   ApplicationEventPublisher events) {
        this.conversations = conversations;
        this.members = members;
        this.messages = messages;
        this.access = access;
        this.messageViews = messageViews;
        this.media = media;
        this.users = users;
        this.properties = properties;
        this.clock = clock;
        this.events = events;
    }

    // ---------------------------------------------------------------- public module API (ConversationService)

    @Override
    @Transactional
    public ConversationSummary create(CreateConversationCommand command) {
        ConversationEntity conversation = newConversation(command.creatorId(), command.title(), command.description(), Set.of());
        return summary(conversation);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConversationSummary> findById(UUID conversationId) {
        return conversations.findById(conversationId).map(ConversationServiceImpl::summary);
    }

    // ---------------------------------------------------------------- API (ConversationManagementService)

    @Override
    @Transactional
    public ConversationView create(UUID userId, NewConversationCommand command) {
        Set<UUID> memberIds = new HashSet<>(command.memberIds() == null ? Set.of() : command.memberIds());
        memberIds.remove(userId);
        if (memberIds.size() + 1 > properties.maxMembers()) throw new ChatErrors.MemberLimitReachedException();
        if (!memberIds.isEmpty() && !users.findPublicProfiles(memberIds).keySet().containsAll(memberIds)) {
            throw new ChatErrors.InvalidMembersException();
        }
        ConversationEntity conversation = newConversation(userId, command.title(), command.description(), memberIds);
        return view(conversation, ConversationRole.OWNER, null, memberIds.size() + 1L, 0, null);
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationView get(UUID userId, UUID conversationId) {
        ConversationMemberEntity me = access.requireMember(conversationId, userId);
        return detailedView(me);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPage<ConversationView> inbox(UUID userId, boolean adminOnly, String cursor, Integer limit) {
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(cursor);
        List<ConversationMemberEntity> rows = after == null
                ? members.findInbox(userId, adminOnly, size + 1)
                : members.findInboxAfter(userId, adminOnly, after.sortKey(), after.id(), size + 1);
        CursorPage<ConversationMemberEntity> page = CursorPage.of(rows, size,
                row -> new Cursor(row.getConversation().getLastActivityAt(), row.getConversation().getId()).encode());
        if (page.items().isEmpty()) return new CursorPage<>(List.of(), null);

        List<UUID> conversationIds = page.items().stream().map(row -> row.getConversation().getId()).toList();
        Map<UUID, Long> memberCounts = toMap(members.countActiveMembers(conversationIds));
        Map<UUID, Long> unreadCounts = toMap(messages.countUnread(userId, conversationIds));
        Map<UUID, MessageView> lastMessages = lastMessages(page.items(), userId);

        return page.map(row -> {
            ConversationEntity conversation = row.getConversation();
            return view(conversation, row.getRole(), row.getMutedUntil(),
                    memberCounts.getOrDefault(conversation.getId(), 0L),
                    unreadCounts.getOrDefault(conversation.getId(), 0L),
                    conversation.getLastMessageId() == null ? null : lastMessages.get(conversation.getLastMessageId()));
        });
    }

    @Override
    @Transactional
    public ConversationView update(UUID userId, UUID conversationId, UpdateConversationCommand command) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        ConversationEntity conversation = me.getConversation();
        if (command.title() != null) {
            String title = command.title().strip();
            if (!title.isEmpty()) conversation.setTitle(title);
        }
        if (command.description() != null) {
            conversation.setDescription(blankToNull(command.description()));
        }
        if (command.displayPictureKey() != null && !command.displayPictureKey().equals(conversation.getDisplayPictureKey())) {
            String key = media.confirm(MediaPurpose.CONVERSATION_LOGO, conversationId, command.displayPictureKey()).mediaKey();
            media.deleteAfterCommit(conversation.getDisplayPictureKey());
            conversation.setDisplayPictureKey(key);
        }
        events.publishEvent(new ConversationChangedEvent(conversationId));
        return detailedView(me);
    }

    @Override
    @Transactional
    public ConversationView removeDisplayPicture(UUID userId, UUID conversationId) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        ConversationEntity conversation = me.getConversation();
        media.deleteAfterCommit(conversation.getDisplayPictureKey());
        conversation.setDisplayPictureKey(null);
        events.publishEvent(new ConversationChangedEvent(conversationId));
        return detailedView(me);
    }

    @Override
    @Transactional(readOnly = true)
    public UploadTicket createDisplayPictureUpload(UUID userId, UUID conversationId, String contentType, long sizeBytes) {
        access.requireAdmin(conversationId, userId);
        return media.createUpload(MediaPurpose.CONVERSATION_LOGO, conversationId, contentType, sizeBytes);
    }

    @Override
    @Transactional
    public void archive(UUID userId, UUID conversationId) {
        ConversationMemberEntity me = access.requireOwner(conversationId, userId);
        me.getConversation().setStatus(ConversationStatus.ARCHIVED);
        events.publishEvent(new ConversationChangedEvent(conversationId));
        log.info("chat.conversation_archived conversationId={}", conversationId);
    }

    @Override
    @Transactional
    public ConversationView pin(UUID userId, UUID conversationId, UUID messageId) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        ConversationEntity conversation = me.getConversation();
        MessageEntity message = messages.findInConversation(conversationId, messageId)
                .filter(found -> !found.isDeleted())
                .orElseThrow(ChatErrors.MessageNotFoundException::new);
        if (!conversation.isPinned(message.getId())) {
            if (conversation.getPinnedMessages().size() >= properties.maxPinnedMessages()) {
                throw new ChatErrors.PinLimitReachedException();
            }
            conversation.getPinnedMessages().add(new PinnedMessage(message.getId(), userId, clock.instant()));
            events.publishEvent(new ConversationChangedEvent(conversationId));
        }
        return detailedView(me);
    }

    @Override
    @Transactional
    public ConversationView unpin(UUID userId, UUID conversationId, UUID messageId) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        if (me.getConversation().getPinnedMessages().removeIf(pin -> pin.getMessageId().equals(messageId))) {
            events.publishEvent(new ConversationChangedEvent(conversationId));
        }
        return detailedView(me);
    }

    // ---------------------------------------------------------------- helpers

    private ConversationEntity newConversation(UUID creatorId, String title, String description, Collection<UUID> memberIds) {
        Instant now = clock.instant();
        ConversationEntity conversation = conversations.save(new ConversationEntity(
                TimeOrderedIds.newId(), ConversationType.GROUP, title.strip(), blankToNull(description), creatorId, now));
        List<ConversationMemberEntity> rows = new ArrayList<>();
        rows.add(new ConversationMemberEntity(TimeOrderedIds.newId(), conversation, creatorId, ConversationRole.OWNER, now));
        memberIds.forEach(memberId -> rows.add(
                new ConversationMemberEntity(TimeOrderedIds.newId(), conversation, memberId, ConversationRole.MEMBER, now)));
        members.saveAll(rows);
        // Every member's inbox gains the chat (the creator's other devices included).
        events.publishEvent(new MembersChangedEvent(conversation.getId(),
                rows.stream().map(ConversationMemberEntity::getUserId).collect(java.util.stream.Collectors.toSet()), Set.of(), Set.of()));
        log.info("chat.conversation_created conversationId={} members={}", conversation.getId(), rows.size());
        return conversation;
    }

    private ConversationView detailedView(ConversationMemberEntity me) {
        ConversationEntity conversation = me.getConversation();
        UUID conversationId = conversation.getId();
        long memberCount = members.countByStatus(conversationId, MemberStatus.ACTIVE);
        long unread = toMap(messages.countUnread(me.getUserId(), List.of(conversationId))).getOrDefault(conversationId, 0L);
        MessageView last = conversation.getLastMessageId() == null ? null
                : messages.findById(conversation.getLastMessageId())
                        .map(message -> messageViews.toView(message, me.getUserId()))
                        .orElse(null);
        return view(conversation, me.getRole(), me.getMutedUntil(), memberCount, unread, last);
    }

    private Map<UUID, MessageView> lastMessages(List<ConversationMemberEntity> rows, UUID viewerId) {
        List<UUID> ids = rows.stream()
                .map(row -> row.getConversation().getLastMessageId())
                .filter(Objects::nonNull)
                .toList();
        if (ids.isEmpty()) return Map.of();
        return messageViews.toViews(messages.findAllById(ids), viewerId).stream()
                .collect(Collectors.toMap(MessageView::id, Function.identity()));
    }

    private ConversationView view(ConversationEntity conversation, ConversationRole myRole, Instant mutedUntil,
                                  long memberCount, long unread,
                                  MessageView lastMessage) {
        return new ConversationView(
                conversation.getId(),
                conversation.getType(),
                conversation.getTitle(),
                conversation.getDescription(),
                conversation.getDisplayPictureKey(),
                media.readUrl(conversation.getDisplayPictureKey()),
                conversation.getStatus(),
                conversation.getCreatedBy(),
                memberCount,
                myRole,
                mutedUntil,
                unread,
                conversation.pinnedMessageIds(),
                lastMessage,
                conversation.getLastActivityAt(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt());
    }

    private static ConversationSummary summary(ConversationEntity conversation) {
        return new ConversationSummary(conversation.getId(), conversation.getTitle(), conversation.isActive());
    }

    private static Map<UUID, Long> toMap(List<ConversationCount> counts) {
        return counts.stream().collect(Collectors.toMap(ConversationCount::getConversationId, ConversationCount::getCount));
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
