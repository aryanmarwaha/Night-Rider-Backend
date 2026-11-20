package in.theriders.ride.core.persistence.repository;

import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Aggregates for profile stats (native SQL over ride_participants + rides; uses ix_ride_participants_user_status). */
public interface RideStatsRepository extends Repository<RideParticipantEntity, UUID> {

    interface Totals {
        long getRides();

        long getDistanceMeters();
    }

    interface CoRiderCount {
        UUID getUserId();

        long getRides();
    }

    @Query(value = """
            select count(*) as "rides", coalesce(sum(r.route_distance_meters), 0) as "distanceMeters"
              from ride_participants p
              join rides r on r.id = p.ride_id and r.status = 'COMPLETED'
             where p.user_id = :userId and p.status = 'JOINED'""", nativeQuery = true)
    Totals completedTotals(@Param("userId") UUID userId);

    @Query(value = """
            select count(distinct o.user_id)
              from ride_participants me
              join rides r on r.id = me.ride_id and r.status = 'COMPLETED'
              join ride_participants o on o.ride_id = me.ride_id and o.user_id <> me.user_id and o.status = 'JOINED'
             where me.user_id = :userId and me.status = 'JOINED'""", nativeQuery = true)
    long crewCount(@Param("userId") UUID userId);

    @Query(value = """
            select count(*)
              from ride_participants a
              join rides r on r.id = a.ride_id and r.status = 'COMPLETED'
              join ride_participants b on b.ride_id = a.ride_id and b.user_id = :otherId and b.status = 'JOINED'
             where a.user_id = :userId and a.status = 'JOINED'""", nativeQuery = true)
    long ridesTogether(@Param("userId") UUID userId, @Param("otherId") UUID otherId);

    /** Most frequent co-riders on completed rides, most rides first. */
    @Query(value = """
            select o.user_id as "userId", count(*) as "rides"
              from ride_participants me
              join rides r on r.id = me.ride_id and r.status = 'COMPLETED'
              join ride_participants o on o.ride_id = me.ride_id and o.user_id <> me.user_id and o.status = 'JOINED'
             where me.user_id = :userId and me.status = 'JOINED'
             group by o.user_id
             order by count(*) desc, o.user_id
             limit :limit""", nativeQuery = true)
    List<CoRiderCount> topCoRiders(@Param("userId") UUID userId, @Param("limit") int limit);

    @Query(value = """
            select count(*)
              from ride_participants p
              join rides r on r.id = p.ride_id and r.status in ('SCHEDULED', 'ONGOING')
             where p.user_id = :userId and p.status in ('JOINED', 'PENDING')""", nativeQuery = true)
    long upcomingCount(@Param("userId") UUID userId);

    @Query(value = "select count(*) from ride_bookmarks where user_id = :userId", nativeQuery = true)
    long savedCount(@Param("userId") UUID userId);
}
