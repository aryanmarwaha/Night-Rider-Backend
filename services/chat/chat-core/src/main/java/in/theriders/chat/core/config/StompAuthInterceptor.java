package in.theriders.chat.core.config;

import in.theriders.platform.web.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/**
 * Authenticates chat WebSocket sessions. The HTTP upgrade itself is public (mobile WebSocket clients can't rely on
 * auth headers surviving proxies), so the access token travels in the STOMP {@code CONNECT} frame's
 * {@code Authorization: Bearer …} header and is validated with the same decoder as the REST API.
 * <ul>
 *   <li>Only {@code /user/queue/chat} may be subscribed (each user sees only their own events).</li>
 *   <li>{@code SEND} goes to {@code /app/**} only, and is refused once the token has expired (the client reconnects
 *       with a fresh token).</li>
 * </ul>
 * Tokens are never logged.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    static final String USER_QUEUE = "/user/queue/chat";
    private static final String EXPIRES_AT = "theriders.tokenExpiresAt";
    private static final Logger log = LoggerFactory.getLogger(StompAuthInterceptor.class);

    private final JwtDecoder decoder;
    private final Clock clock;

    public StompAuthInterceptor(JwtDecoder decoder, Clock clock) {
        this.decoder = decoder;
        this.clock = clock;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;
        StompCommand command = accessor.getCommand();
        switch (command) {
            case CONNECT, STOMP -> authenticate(accessor);
            case SUBSCRIBE -> {
                requireUser(accessor);
                if (!USER_QUEUE.equals(accessor.getDestination())) throw new MessagingException("Subscription not allowed");
            }
            case SEND -> {
                requireUser(accessor);
                String destination = accessor.getDestination();
                if (destination == null || !destination.startsWith("/app/")) throw new MessagingException("Destination not allowed");
                Map<String, Object> attributes = accessor.getSessionAttributes();
                Object expiresAt = attributes == null ? null : attributes.get(EXPIRES_AT);
                if (expiresAt instanceof Instant at && clock.instant().isAfter(at)) {
                    throw new MessagingException("Token expired");
                }
            }
            default -> {
                // DISCONNECT, UNSUBSCRIBE, ACK, heartbeats: nothing to check.
            }
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new MessagingException("Missing access token");
        }
        try {
            Jwt jwt = decoder.decode(header.substring(7).trim());
            accessor.setUser(new ChatPrincipal(CurrentUser.id(jwt)));
            Map<String, Object> attributes = accessor.getSessionAttributes();
            if (attributes != null && jwt.getExpiresAt() != null) attributes.put(EXPIRES_AT, jwt.getExpiresAt());
        } catch (JwtException | IllegalArgumentException | IllegalStateException ex) {
            log.info("chat.ws_auth_failed reason={}", ex.getClass().getSimpleName());
            throw new MessagingException("Invalid access token");
        }
    }

    private static void requireUser(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof ChatPrincipal)) throw new MessagingException("Not authenticated");
    }
}
