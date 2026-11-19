package in.theriders.chat.core.service;

import java.util.UUID;

/** Who has a live chat WebSocket right now (this instance only; the in-memory broker is single-node). */
public interface ChatPresence {

    boolean isOnline(UUID userId);
}
