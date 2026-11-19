package in.theriders.chat.core.service;

import java.util.UUID;

/** Client → server realtime actions (STOMP {@code SEND}). */
public interface ChatRealtimeService {

    /** Broadcasts "typing" to the other members. Throttled per user and chat; silently ignored for non-members. */
    void typing(UUID userId, UUID conversationId);
}
