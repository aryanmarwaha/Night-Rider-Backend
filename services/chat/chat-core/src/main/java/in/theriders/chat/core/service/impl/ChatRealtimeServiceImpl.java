package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.model.TypingPayload;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import in.theriders.chat.core.service.ChatRealtimeService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Typing indicators: never stored, throttled to one broadcast per user and chat every {@link #THROTTLE}; each lasts
 * {@link #SHOW_FOR} on clients unless refreshed.
 */
@Service
public class ChatRealtimeServiceImpl implements ChatRealtimeService {

    static final Duration THROTTLE = Duration.ofSeconds(3);
    static final Duration SHOW_FOR = Duration.ofSeconds(6);
    private static final int MAX_TRACKED = 50_000;

    private final ConversationMemberRepository members;
    private final ChatRealtimeDispatcher dispatcher;
    private final Clock clock;
    private final Map<String, Instant> lastSent = new ConcurrentHashMap<>();

    public ChatRealtimeServiceImpl(ConversationMemberRepository members, ChatRealtimeDispatcher dispatcher, Clock clock) {
        this.members = members;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Override
    public void typing(UUID userId, UUID conversationId) {
        Instant now = clock.instant();
        String key = userId + ":" + conversationId;
        Instant previous = lastSent.get(key);
        if (previous != null && previous.plus(THROTTLE).isAfter(now)) return;
        boolean member = members.findMember(conversationId, userId).map(ConversationMemberEntity::isActive).orElse(false);
        if (!member) return;
        if (lastSent.size() > MAX_TRACKED) lastSent.clear();
        lastSent.put(key, now);

        TypingPayload payload = new TypingPayload(userId, now.plus(SHOW_FOR));
        for (UUID recipient : members.findActiveUserIds(conversationId)) {
            if (!recipient.equals(userId)) dispatcher.send(recipient, "typing", conversationId, payload);
        }
    }
}
