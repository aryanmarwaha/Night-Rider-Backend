package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.config.ChatPrincipal;
import in.theriders.chat.core.service.ChatPresence;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/** Counts live chat sessions per user (a user may have several devices). Used to skip pushes to online users. */
@Component
public class ChatPresenceTracker implements ChatPresence {

    private final Map<String, UUID> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> counts = new ConcurrentHashMap<>();

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        Principal user = event.getUser();
        String sessionId = StompHeaderAccessor.wrap(event.getMessage()).getSessionId();
        if (!(user instanceof ChatPrincipal principal) || sessionId == null) return;
        if (sessions.putIfAbsent(sessionId, principal.userId()) == null) {
            counts.merge(principal.userId(), 1, Integer::sum);
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        UUID userId = sessions.remove(event.getSessionId());
        if (userId != null) counts.computeIfPresent(userId, (id, count) -> count <= 1 ? null : count - 1);
    }

    @Override
    public boolean isOnline(UUID userId) {
        return counts.containsKey(userId);
    }
}
