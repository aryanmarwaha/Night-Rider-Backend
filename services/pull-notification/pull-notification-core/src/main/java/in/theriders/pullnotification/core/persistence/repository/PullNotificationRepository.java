package in.theriders.pullnotification.core.persistence.repository;

import in.theriders.pullnotification.core.persistence.entity.PullNotificationEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PullNotificationRepository extends JpaRepository<PullNotificationEntity, UUID> {

    /** Unread, unexpired notifications grouped by their badge state (few groups, so the summary is one cheap query). */
    interface BadgeGroup {
        String getBadgeTargets();

        String getClearedBadges();

        long getCount();
    }

    boolean existsByRecipientIdAndDedupeKey(UUID recipientId, String dedupeKey);

    @Query(value = """
            select badge_targets as "badgeTargets", cleared_badges as "clearedBadges", count(*) as "count"
              from pull_notifications
             where recipient_id = :recipientId and read_at is null and expires_at > :now
             group by badge_targets, cleared_badges""", nativeQuery = true)
    List<BadgeGroup> unreadBadgeGroups(@Param("recipientId") UUID recipientId, @Param("now") Instant now);

    @Query(value = """
            select * from pull_notifications
             where recipient_id = :recipientId and expires_at > :now
             order by created_at desc, id desc
             limit :limit""", nativeQuery = true)
    List<PullNotificationEntity> findPage(@Param("recipientId") UUID recipientId, @Param("now") Instant now,
                                          @Param("limit") int limit);

    @Query(value = """
            select * from pull_notifications
             where recipient_id = :recipientId and expires_at > :now
               and (created_at < :beforeAt or (created_at = :beforeAt and id < :beforeId))
             order by created_at desc, id desc
             limit :limit""", nativeQuery = true)
    List<PullNotificationEntity> findPageBefore(@Param("recipientId") UUID recipientId, @Param("now") Instant now,
                                                @Param("beforeAt") Instant beforeAt, @Param("beforeId") UUID beforeId,
                                                @Param("limit") int limit);

    @Modifying
    @Query("update PullNotificationEntity n set n.readAt = :now where n.id = :id and n.recipientId = :recipientId and n.readAt is null")
    int markRead(@Param("recipientId") UUID recipientId, @Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Query("update PullNotificationEntity n set n.readAt = :now where n.recipientId = :recipientId and n.readAt is null and n.createdAt <= :now")
    int markAllRead(@Param("recipientId") UUID recipientId, @Param("now") Instant now);

    /** Adds {@code target} to cleared_badges of unread notifications that show a dot there (and haven't cleared it). */
    @Modifying
    @Query(value = """
            update pull_notifications
               set cleared_badges = case when cleared_badges = '' then :target else cleared_badges || ',' || :target end
             where recipient_id = :recipientId and read_at is null
               and (',' || badge_targets || ',') like ('%,' || :target || ',%')
               and (',' || cleared_badges || ',') not like ('%,' || :target || ',%')""", nativeQuery = true)
    int clearBadge(@Param("recipientId") UUID recipientId, @Param("target") String target);

    @Modifying
    @Query(value = """
            delete from pull_notifications where id in (
                select id from pull_notifications where expires_at <= :now limit :batch)""", nativeQuery = true)
    int deleteExpired(@Param("now") Instant now, @Param("batch") int batch);

    @Modifying
    @Query("delete from PullNotificationEntity n where n.recipientId = :recipientId")
    int deleteAllForRecipient(@Param("recipientId") UUID recipientId);
}
