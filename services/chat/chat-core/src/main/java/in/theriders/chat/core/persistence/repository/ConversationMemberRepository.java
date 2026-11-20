package in.theriders.chat.core.persistence.repository;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.entity.MemberStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Keyset-paged lists are native SQL: they compare UUIDs with {@code <}/{@code >} as a tie-breaker, which Postgres
 * supports natively.
 */
public interface ConversationMemberRepository extends JpaRepository<ConversationMemberEntity, UUID> {

    @Query("select m from ConversationMemberEntity m where m.conversation.id = :conversationId and m.userId = :userId")
    Optional<ConversationMemberEntity> findMember(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);

    @Query("select m from ConversationMemberEntity m where m.conversation.id = :conversationId and m.userId in :userIds")
    List<ConversationMemberEntity> findMembers(@Param("conversationId") UUID conversationId,
                                               @Param("userIds") Collection<UUID> userIds);

    @Query("select count(m) from ConversationMemberEntity m where m.conversation.id = :conversationId and m.status = :status")
    long countByStatus(@Param("conversationId") UUID conversationId, @Param("status") MemberStatus status);

    /** Oldest active members with the given role (for ownership hand-over). */
    @Query("""
            select m from ConversationMemberEntity m
             where m.conversation.id = :conversationId and m.status = :status and m.role = :role
             order by m.joinedAt asc, m.id asc""")
    List<ConversationMemberEntity> findOldestWithRole(@Param("conversationId") UUID conversationId,
                                                      @Param("status") MemberStatus status,
                                                      @Param("role") ConversationRole role,
                                                      Pageable pageable);

    @Query(value = """
            select m.conversation_id as "conversationId", count(*) as "count"
              from conversation_members m
             where m.conversation_id in (:conversationIds) and m.status = 'ACTIVE'
             group by m.conversation_id""", nativeQuery = true)
    List<ConversationCount> countActiveMembers(@Param("conversationIds") Collection<UUID> conversationIds);

    /**
     * Inbox, first page: the user's active memberships of active conversations, most recent activity first.
     * {@code adminOnly} keeps only group chats where the user is OWNER or ADMIN (the "link a chat to a ride" picker).
     */
    @Query(value = """
            select m.* from conversation_members m
              join conversations c on c.id = m.conversation_id
             where m.user_id = :userId and m.status = 'ACTIVE' and c.status = 'ACTIVE'
               and (:adminOnly = false or (m.role in ('OWNER', 'ADMIN') and c.type = 'GROUP'))
             order by c.last_activity_at desc, c.id desc
             limit :limit""", nativeQuery = true)
    List<ConversationMemberEntity> findInbox(@Param("userId") UUID userId,
                                             @Param("adminOnly") boolean adminOnly,
                                             @Param("limit") int limit);

    /** Inbox, next page after the cursor {@code (lastActivityAt, conversationId)}. */
    @Query(value = """
            select m.* from conversation_members m
              join conversations c on c.id = m.conversation_id
             where m.user_id = :userId and m.status = 'ACTIVE' and c.status = 'ACTIVE'
               and (:adminOnly = false or (m.role in ('OWNER', 'ADMIN') and c.type = 'GROUP'))
               and (c.last_activity_at < :afterAt or (c.last_activity_at = :afterAt and c.id < :afterId))
             order by c.last_activity_at desc, c.id desc
             limit :limit""", nativeQuery = true)
    List<ConversationMemberEntity> findInboxAfter(@Param("userId") UUID userId,
                                                  @Param("adminOnly") boolean adminOnly,
                                                  @Param("afterAt") Instant afterAt,
                                                  @Param("afterId") UUID afterId,
                                                  @Param("limit") int limit);

    @Query(value = """
            select * from conversation_members
             where conversation_id = :conversationId and status = 'ACTIVE'
             order by joined_at asc, id asc
             limit :limit""", nativeQuery = true)
    List<ConversationMemberEntity> findActivePage(@Param("conversationId") UUID conversationId, @Param("limit") int limit);

    @Query(value = """
            select * from conversation_members
             where conversation_id = :conversationId and status = 'ACTIVE'
               and (joined_at > :afterAt or (joined_at = :afterAt and id > :afterId))
             order by joined_at asc, id asc
             limit :limit""", nativeQuery = true)
    List<ConversationMemberEntity> findActivePageAfter(@Param("conversationId") UUID conversationId,
                                                       @Param("afterAt") Instant afterAt,
                                                       @Param("afterId") UUID afterId,
                                                       @Param("limit") int limit);

    /** User ids of the active members (realtime fan-out). */
    @Query("select m.userId from ConversationMemberEntity m where m.conversation.id = :conversationId and m.status = :status")
    List<UUID> findUserIdsWithStatus(@Param("conversationId") UUID conversationId, @Param("status") MemberStatus status);

    default List<UUID> findActiveUserIds(UUID conversationId) {
        return findUserIdsWithStatus(conversationId, MemberStatus.ACTIVE);
    }

    /** Active members muted until after {@code now} (no push). */
    @Query("""
            select m.userId from ConversationMemberEntity m
             where m.conversation.id = :conversationId and m.status = :status and m.mutedUntil > :now""")
    List<UUID> findMutedUserIds(@Param("conversationId") UUID conversationId,
                                @Param("status") MemberStatus status,
                                @Param("now") java.time.Instant now);

    /** Conversations the user is a member of with {@code status}. */
    @Query("select m.conversation.id from ConversationMemberEntity m where m.userId = :userId and m.status = :status")
    List<UUID> findConversationIdsOfUser(@Param("userId") UUID userId, @Param("status") MemberStatus status);
}
