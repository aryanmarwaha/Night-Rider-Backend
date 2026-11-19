package in.theriders.chat.core.config;

import java.security.Principal;
import java.util.UUID;

/** The authenticated user of a chat WebSocket session; its name is the user id (STOMP user destinations use it). */
public record ChatPrincipal(UUID userId) implements Principal {

    @Override
    public String getName() {
        return userId.toString();
    }
}
