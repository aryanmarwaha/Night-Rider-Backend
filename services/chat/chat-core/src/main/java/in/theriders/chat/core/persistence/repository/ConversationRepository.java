package in.theriders.chat.core.persistence.repository;

import in.theriders.chat.core.persistence.entity.ConversationEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<ConversationEntity, UUID> {

    /**
     * Bulk update (no version bump, no lost update with concurrent senders): only moves forward in time.
     * Flushes pending inserts first so the message row exists.
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update ConversationEntity c
               set c.lastMessageId = :messageId, c.lastActivityAt = :at
             where c.id = :conversationId and c.lastActivityAt <= :at""")
    int recordLastMessage(@Param("conversationId") UUID conversationId,
                          @Param("messageId") UUID messageId,
                          @Param("at") Instant at);
}
