package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.model.ChatSocketEvent;
import in.theriders.chat.core.model.ConversationChangePayload;
import in.theriders.chat.core.model.ConversationChangedEvent;
import in.theriders.chat.core.model.MemberChangePayload;
import in.theriders.chat.core.model.MemberView;
import in.theriders.chat.core.model.MembersChangedEvent;
import in.theriders.chat.core.model.MessageChangeKind;
import in.theriders.chat.core.model.MessageChangedEvent;
import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.model.ReadMarkerMovedEvent;
import in.theriders.chat.core.model.ReadMarkerPayload;
import in.theriders.chat.core.persistence.entity.ConversationEntity;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.entity.MemberStatus;
import in.theriders.chat.core.persistence.entity.MessageEntity;
import in.theriders.chat.core.persistence.entity.MessageType;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import in.theriders.chat.core.persistence.repository.ConversationRepository;
import in.theriders.chat.core.persistence.repository.MessageRepository;
import in.theriders.chat.core.service.ChatPresence;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.pushnotification.api.model.PushMessage;
import in.theriders.pushnotification.api.service.PushNotificationService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Turns committed chat changes into WebSocket events on each member's {@code /user/queue/chat}, and new messages
 * into FCM pushes for members who aren't connected.
 * <ul>
 *   <li>Runs AFTER_COMMIT, so clients never see data that rolled back; reads happen in a fresh read-only transaction.</li>
 *   <li>Never throws: realtime is best effort and clients re-sync over REST on reconnect.</li>
 *   <li>Message views are built per viewer only when the message references a ride (ride visibility is per user).</li>
 * </ul>
 */
@Component
class ChatRealtimeDispatcher {

    static final String QUEUE = "/queue/chat";
    private static final Logger log = LoggerFactory.getLogger(ChatRealtimeDispatcher.class);
    private static final int PREVIEW_LENGTH = 120;

    private final SimpMessagingTemplate messaging;
    private final TransactionTemplate readOnly;
    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final ConversationMemberRepository members;
    private final MessageViewAssembler views;
    private final MediaStorageService media;
    private final UserLookupService users;
    private final ChatPresence presence;
    private final PushNotificationService push;
    private final Clock clock;

    ChatRealtimeDispatcher(SimpMessagingTemplate messaging,
                           PlatformTransactionManager transactionManager,
                           MessageRepository messages,
                           ConversationRepository conversations,
                           ConversationMemberRepository members,
                           MessageViewAssembler views,
                           MediaStorageService media,
                           UserLookupService users,
                           ChatPresence presence,
                           PushNotificationService push,
                           Clock clock) {
        this.messaging = messaging;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
        // AFTER_COMMIT still has the old transaction's resources bound: work in a new one.
        this.readOnly.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.messages = messages;
        this.conversations = conversations;
        this.members = members;
        this.views = views;
        this.media = media;
        this.users = users;
        this.presence = presence;
        this.push = push;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- messages

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onMessageChanged(MessageChangedEvent event) {
        safely("message", () -> {
            Outbox outbox = readOnly.execute(status -> {
                MessageEntity message = messages.findById(event.messageId()).orElse(null);
                if (message == null) return null;
                List<UUID> recipients = members.findActiveUserIds(event.conversationId());
                Map<UUID, MessageView> perUser = new HashMap<>();
                boolean perViewer = message.getMessageType() == MessageType.RIDE || message.getMessageType() == MessageType.SYSTEM;
                if (perViewer) {
                    recipients.forEach(userId -> perUser.put(userId, views.toView(message, userId)));
                } else if (!recipients.isEmpty()) {
                    MessageView shared = views.toView(message, recipients.getFirst());
                    recipients.forEach(userId -> perUser.put(userId, shared));
                }
                PushMessage pushMessage = null;
                Set<UUID> pushTo = Set.of();
                if (event.kind() == MessageChangeKind.CREATED && message.getSenderId() != null && !perUser.isEmpty()) {
                    MessageView any = perUser.values().iterator().next();
                    pushMessage = pushFor(message.getConversation(), any);
                    pushTo = offlineRecipients(event.conversationId(), recipients, message.getSenderId());
                }
                return new Outbox(perUser, pushMessage, pushTo);
            });
            if (outbox == null) return;
            String type = switch (event.kind()) {
                case CREATED -> "message.created";
                case UPDATED -> "message.updated";
                case DELETED -> "message.deleted";
            };
            outbox.views().forEach((userId, view) -> send(userId, type, event.conversationId(), view));
            if (outbox.push() != null && !outbox.pushTo().isEmpty()) push.sendToUsers(outbox.pushTo(), outbox.push());
        });
    }

    private record Outbox(Map<UUID, MessageView> views, PushMessage push, Set<UUID> pushTo) {
    }

    private Set<UUID> offlineRecipients(UUID conversationId, List<UUID> recipients, UUID senderId) {
        Set<UUID> muted = new HashSet<>(members.findMutedUserIds(conversationId, MemberStatus.ACTIVE, clock.instant()));
        Set<UUID> result = new LinkedHashSet<>();
        for (UUID userId : recipients) {
            if (!userId.equals(senderId) && !muted.contains(userId) && !presence.isOnline(userId)) result.add(userId);
        }
        return result;
    }

    private static PushMessage pushFor(ConversationEntity conversation, MessageView view) {
        String name = view.sender() != null && view.sender().displayName() != null ? view.sender().displayName() : "Someone";
        String body = switch (view.messageType()) {
            case PLAIN_TEXT -> name + ": " + truncate(view.content());
            case PLAIN_TEXT_WITH_IMAGES -> {
                int count = view.metadata() == null || view.metadata().images() == null ? 1 : view.metadata().images().size();
                String photos = count == 1 ? "a photo" : count + " photos";
                yield view.content() == null || view.content().isBlank()
                        ? name + " sent " + photos
                        : name + " sent " + photos + ": " + truncate(view.content());
            }
            case RIDE -> name + " shared a ride" + (view.ride() != null ? ": " + view.ride().title() : "");
            case SYSTEM -> name;
        };
        return new PushMessage(
                "chat.message",
                conversation.getTitle(),
                body,
                Map.of("conversationId", conversation.getId().toString(), "messageId", view.id().toString()),
                conversation.getId().toString(),
                "New message");
    }

    private static String truncate(String text) {
        if (text == null) return "";
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= PREVIEW_LENGTH ? flat : flat.substring(0, PREVIEW_LENGTH - 1) + "…";
    }

    // ---------------------------------------------------------------- conversations & members

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onConversationChanged(ConversationChangedEvent event) {
        safely("conversation", () -> {
            Snapshot snapshot = readOnly.execute(status -> snapshot(event.conversationId()));
            if (snapshot == null) return;
            snapshot.recipients().forEach(userId -> send(userId, "conversation.updated", event.conversationId(), snapshot.payload()));
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onMembersChanged(MembersChangedEvent event) {
        safely("members", () -> {
            record Changes(Snapshot snapshot, List<MemberView> upserted) {
            }
            Changes changes = readOnly.execute(status -> {
                Snapshot snapshot = snapshot(event.conversationId());
                if (snapshot == null) return null;
                Set<UUID> touched = new LinkedHashSet<>(event.added());
                touched.addAll(event.roleChanged());
                List<MemberView> upserted = new ArrayList<>();
                if (!touched.isEmpty()) {
                    Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(touched);
                    for (ConversationMemberEntity row : members.findMembers(event.conversationId(), touched)) {
                        if (!row.isActive()) continue;
                        UserPublicProfile profile = profiles.get(row.getUserId());
                        upserted.add(new MemberView(row.getUserId(), profile == null ? null : profile.displayName(),
                                row.getRole(), row.getJoinedAt(), row.getLastReadMessageId()));
                    }
                }
                return new Changes(snapshot, upserted);
            });
            if (changes == null) return;
            UUID conversationId = event.conversationId();
            MemberChangePayload payload = new MemberChangePayload(changes.upserted(), List.copyOf(event.removed()),
                    changes.snapshot().payload().memberCount());
            for (UUID userId : changes.snapshot().recipients()) {
                if (event.added().contains(userId)) send(userId, "conversation.added", conversationId, changes.snapshot().payload());
                send(userId, "member.changed", conversationId, payload);
            }
            for (UUID userId : event.removed()) {
                send(userId, "conversation.removed", conversationId, changes.snapshot().payload());
            }
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onReadMarkerMoved(ReadMarkerMovedEvent event) {
        safely("read", () -> {
            List<UUID> recipients = readOnly.execute(status -> members.findActiveUserIds(event.conversationId()));
            if (recipients == null) return;
            ReadMarkerPayload payload = new ReadMarkerPayload(event.userId(), event.lastReadMessageId());
            recipients.forEach(userId -> send(userId, "read.updated", event.conversationId(), payload));
        });
    }

    private record Snapshot(ConversationChangePayload payload, List<UUID> recipients) {
    }

    private Snapshot snapshot(UUID conversationId) {
        ConversationEntity conversation = conversations.findById(conversationId).orElse(null);
        if (conversation == null) return null;
        List<UUID> recipients = members.findActiveUserIds(conversationId);
        ConversationChangePayload payload = new ConversationChangePayload(
                conversation.getId(),
                conversation.getType(),
                conversation.getTitle(),
                conversation.getDescription(),
                conversation.getDisplayPictureKey() == null ? null : media.readUrl(conversation.getDisplayPictureKey()),
                conversation.getStatus(),
                recipients.size(),
                conversation.pinnedMessageIds(),
                conversation.getLastActivityAt());
        return new Snapshot(payload, recipients);
    }

    // ---------------------------------------------------------------- plumbing

    void send(UUID userId, String type, UUID conversationId, Object payload) {
        messaging.convertAndSendToUser(userId.toString(), QUEUE, new ChatSocketEvent(type, conversationId, clock.instant(), payload));
    }

    private static void safely(String what, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException ex) {
            log.warn("chat.realtime_failed event={} reason={}", what, ex.getClass().getSimpleName());
        }
    }
}
