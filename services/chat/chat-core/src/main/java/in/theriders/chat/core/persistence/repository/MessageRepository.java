package in.theriders.chat.core.persistence.repository;

import in.theriders.chat.core.persistence.entity.MessageEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Message ids are UUIDv7 (time-ordered), so paging uses the id as the cursor. Paging queries are native SQL because
 * they compare UUIDs with {@code <}/{@code >}.
 */
public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

    @Query("select m from MessageEntity m where m.id = :messageId and m.conversation.id = :conversationId")
    Optional<MessageEntity> findInConversation(@Param("conversationId") UUID conversationId, @Param("messageId") UUID messageId);

    @Query("""
            select m from MessageEntity m
             where m.conversation.id = :conversationId and m.senderId = :senderId and m.clientMessageId = :clientMessageId""")
    Optional<MessageEntity> findByClientMessageId(@Param("conversationId") UUID conversationId,
                                                  @Param("senderId") UUID senderId,
                                                  @Param("clientMessageId") UUID clientMessageId);

    /** Newest first. */
    @Query(value = """
            select * from messages where conversation_id = :conversationId
             order by id desc limit :limit""", nativeQuery = true)
    List<MessageEntity> findLatest(@Param("conversationId") UUID conversationId, @Param("limit") int limit);

    /** Older than {@code before}, newest first. */
    @Query(value = """
            select * from messages where conversation_id = :conversationId and id < :before
             order by id desc limit :limit""", nativeQuery = true)
    List<MessageEntity> findBefore(@Param("conversationId") UUID conversationId, @Param("before") UUID before,
                                   @Param("limit") int limit);

    /** Newer than {@code after}, oldest first (polling for new messages). */
    @Query(value = """
            select * from messages where conversation_id = :conversationId and id > :after
             order by id asc limit :limit""", nativeQuery = true)
    List<MessageEntity> findAfter(@Param("conversationId") UUID conversationId, @Param("after") UUID after,
                                  @Param("limit") int limit);

    /**
     * Unread messages per conversation for one user: newer than their read marker, not their own, not deleted,
     * not SYSTEM.
     */
    @Query(value = """
            select msg.conversation_id as "conversationId", count(*) as "count"
              from messages msg
              join conversation_members mem on mem.conversation_id = msg.conversation_id and mem.user_id = :userId
             where msg.conversation_id in (:conversationIds)
               and msg.message_type <> 'SYSTEM'
               and msg.deleted_at is null
               and msg.sender_id <> :userId
               and (mem.last_read_message_id is null or msg.id > mem.last_read_message_id)
             group by msg.conversation_id""", nativeQuery = true)
    List<ConversationCount> countUnread(@Param("userId") UUID userId,
                                        @Param("conversationIds") Collection<UUID> conversationIds);
}
