package in.theriders.chat.core.web;

import in.theriders.chat.core.config.ChatPrincipal;
import in.theriders.chat.core.service.ChatRealtimeService;
import java.security.Principal;
import java.util.UUID;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

/** STOMP {@code SEND} destinations under {@code /app}. Sending messages stays REST (idempotent, validated). */
@Controller
public class ChatSocketControllerV1 {

    private final ChatRealtimeService realtime;

    public ChatSocketControllerV1(ChatRealtimeService realtime) {
        this.realtime = realtime;
    }

    /** Body is ignored. */
    @MessageMapping("/conversations/{conversationId}/typing")
    public void typing(@DestinationVariable UUID conversationId, Principal principal) {
        if (principal instanceof ChatPrincipal user) realtime.typing(user.userId(), conversationId);
    }
}
