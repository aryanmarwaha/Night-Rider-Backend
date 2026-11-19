package in.theriders.chat.core.persistence.repository;

import java.util.UUID;

/** Native-query projection: a count per conversation. */
public interface ConversationCount {

    UUID getConversationId();

    long getCount();
}
