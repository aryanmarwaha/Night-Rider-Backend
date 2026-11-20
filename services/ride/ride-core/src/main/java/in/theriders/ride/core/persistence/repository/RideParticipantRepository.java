package in.theriders.ride.core.persistence.repository;

import in.theriders.ride.core.persistence.entity.ParticipantRole;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideParticipantRepository extends JpaRepository<RideParticipantEntity, UUID> {

    @Query("select p from RideParticipantEntity p where p.ride.id = :rideId and p.userId = :userId")
    Optional<RideParticipantEntity> findParticipant(@Param("rideId") UUID rideId, @Param("userId") UUID userId);

    @Query("select p from RideParticipantEntity p where p.ride.id = :rideId and p.status = :status")
    List<RideParticipantEntity> findByRideAndStatus(@Param("rideId") UUID rideId, @Param("status") ParticipantStatus status);

    @Query("select p from RideParticipantEntity p where p.ride.id = :rideId and p.addedToConversation = true")
    List<RideParticipantEntity> findAddedToConversation(@Param("rideId") UUID rideId);

    /** The user's participations in every other ride linked to the conversation. */
    @Query("""
            select p from RideParticipantEntity p
             where p.userId = :userId and p.ride.conversationId = :conversationId and p.ride.id <> :excludedRideId""")
    List<RideParticipantEntity> findInOtherRidesOfConversation(@Param("userId") UUID userId,
                                                              @Param("conversationId") UUID conversationId,
                                                              @Param("excludedRideId") UUID excludedRideId);

    /** The viewer's participation in each of the given rides (for "myParticipation" in views). */
    @Query("select p from RideParticipantEntity p where p.userId = :userId and p.ride.id in :rideIds")
    List<RideParticipantEntity> findForUser(@Param("userId") UUID userId, @Param("rideIds") Collection<UUID> rideIds);

    /** The first {@code perRide} JOINED riders (by join time) of each ride, for avatar stacks on cards. */
    @Query(value = """
            select x.ride_id as "rideId", x.user_id as "userId" from (
                select p.ride_id, p.user_id,
                       row_number() over (partition by p.ride_id order by p.joined_at asc, p.id asc) as rn
                  from ride_participants p
                 where p.ride_id in (:rideIds) and p.status = 'JOINED'
            ) x
             where x.rn <= :perRide
             order by x.ride_id, x.rn""", nativeQuery = true)
    List<RiderPreviewRow> findRiderPreviews(@Param("rideIds") Collection<UUID> rideIds, @Param("perRide") int perRide);

    @Query(value = """
            select * from ride_participants
             where ride_id = :rideId and status = :status
             order by requested_at asc, id asc
             limit :limit""", nativeQuery = true)
    List<RideParticipantEntity> findPage(@Param("rideId") UUID rideId, @Param("status") String status,
                                         @Param("limit") int limit);

    @Query(value = """
            select * from ride_participants
             where ride_id = :rideId and status = :status
               and (requested_at > :afterAt or (requested_at = :afterAt and id > :afterId))
             order by requested_at asc, id asc
             limit :limit""", nativeQuery = true)
    List<RideParticipantEntity> findPageAfter(@Param("rideId") UUID rideId, @Param("status") String status,
                                              @Param("afterAt") Instant afterAt, @Param("afterId") UUID afterId,
                                              @Param("limit") int limit);

    /**
     * Riders who were JOINED on a non-cancelled ride together with {@code userId}, one row per co-rider: the most
     * recent shared ride (by start time). Newest first.
     */
    @Query(value = """
            select x.user_id as "userId", x.ride_id as "rideId", x.title as "rideTitle",
                   x.starts_at as "startsAt", x.status as "rideStatus" from (
                select o.user_id, r.id as ride_id, r.title, r.starts_at, r.status,
                       row_number() over (partition by o.user_id order by r.starts_at desc, r.id desc) as rn
                  from ride_participants me
                  join ride_participants o on o.ride_id = me.ride_id and o.user_id <> me.user_id and o.status = 'JOINED'
                  join rides r on r.id = me.ride_id and r.status <> 'CANCELLED'
                 where me.user_id = :userId and me.status = 'JOINED'
            ) x
             where x.rn = 1
             order by x.starts_at desc, x.user_id
             limit :limit""", nativeQuery = true)
    List<CoRiderRow> findCoRiders(@Param("userId") UUID userId, @Param("limit") int limit);

    /** Ids of rides in {@code rideStatuses} where the user has {@code role} and one of {@code statuses}. */
    @Query("""
            select p.ride.id from RideParticipantEntity p
             where p.userId = :userId and p.role = :role and p.status in :statuses and p.ride.status in :rideStatuses""")
    List<UUID> findRideIds(@Param("userId") UUID userId, @Param("role") ParticipantRole role,
                           @Param("statuses") Collection<ParticipantStatus> statuses,
                           @Param("rideStatuses") Collection<RideStatus> rideStatuses);
}
