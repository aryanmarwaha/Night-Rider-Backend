package in.theriders.ride.core.persistence.repository;

import in.theriders.ride.core.persistence.entity.RideBookmarkEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideBookmarkRepository extends JpaRepository<RideBookmarkEntity, UUID> {

    @Query("select b from RideBookmarkEntity b where b.ride.id = :rideId and b.userId = :userId")
    Optional<RideBookmarkEntity> findBookmark(@Param("rideId") UUID rideId, @Param("userId") UUID userId);

    /** Which of the given rides the user bookmarked (one query per page of rides). */
    @Query("select b.ride.id from RideBookmarkEntity b where b.userId = :userId and b.ride.id in :rideIds")
    List<UUID> findBookmarkedRideIds(@Param("userId") UUID userId, @Param("rideIds") Collection<UUID> rideIds);

    /** Newest bookmarks first. */
    @Query(value = """
            select * from ride_bookmarks where user_id = :userId
             order by created_at desc, id desc limit :limit""", nativeQuery = true)
    List<RideBookmarkEntity> findPage(@Param("userId") UUID userId, @Param("limit") int limit);

    @Query(value = """
            select * from ride_bookmarks where user_id = :userId
               and (created_at < :beforeAt or (created_at = :beforeAt and id < :beforeId))
             order by created_at desc, id desc limit :limit""", nativeQuery = true)
    List<RideBookmarkEntity> findPageAfter(@Param("userId") UUID userId, @Param("beforeAt") Instant beforeAt,
                                           @Param("beforeId") UUID beforeId, @Param("limit") int limit);
}
