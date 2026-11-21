package in.theriders.ride.core.service.impl;

import in.theriders.platform.common.Cursor;
import in.theriders.ride.core.persistence.entity.RideEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Dynamic keyset-paginated ride searches as native SQL (filters vary per request; the {@code (starts_at, id)}
 * cursor compares UUIDs, which Postgres supports directly). Every value is a bound parameter.
 */
@Component
class RideQueries {

    @PersistenceContext
    private EntityManager entityManager;

    /** Bounding box for "near" searches. */
    record Box(double minLat, double maxLat, double minLng, double maxLng) {
    }

    record DiscoveryFilter(
            UUID conversationId,
            UUID organizerId,
            boolean publicOnly,
            String status,
            Box box,
            Instant from,
            Instant to,
            String vehicleType,
            /* Lower-cased LIKE patterns ("%word%", wildcards escaped); every one must match. */
            List<String> wordPatterns,
            Integer minMeters,
            Integer maxMeters,
            Integer minDurationMin,
            Integer maxDurationMin,
            List<String> difficulties,
            boolean hasSpots) {
    }

    /** Ordered by {@code starts_at, id} ascending. */
    List<RideEntity> discover(DiscoveryFilter filter, Cursor after, int limit) {
        Map<String, Object> params = new LinkedHashMap<>();
        StringBuilder sql = new StringBuilder("select r.* from rides r where 1 = 1");
        appendDiscoveryWhere(sql, filter, params);
        if (after != null) {
            sql.append(" and (r.starts_at > :afterAt or (r.starts_at = :afterAt and r.id > :afterId))");
            params.put("afterAt", after.sortKey());
            params.put("afterId", after.id());
        }
        sql.append(" order by r.starts_at asc, r.id asc limit :limit");
        params.put("limit", limit);
        return run(sql.toString(), params);
    }

    /** Number of rides {@link #discover} would return across all pages, counting at most {@code cap}. */
    int countDiscover(DiscoveryFilter filter, int cap) {
        Map<String, Object> params = new LinkedHashMap<>();
        StringBuilder inner = new StringBuilder("select 1 from rides r where 1 = 1");
        appendDiscoveryWhere(inner, filter, params);
        inner.append(" limit :cap");
        params.put("cap", cap);
        Query query = entityManager.createNativeQuery("select count(*) from (" + inner + ") matches");
        params.forEach(query::setParameter);
        return ((Number) query.getSingleResult()).intValue();
    }

    private static void appendDiscoveryWhere(StringBuilder sql, DiscoveryFilter filter, Map<String, Object> params) {
        if (filter.publicOnly()) sql.append(" and r.visibility = 'PUBLIC'");
        if (filter.conversationId() != null) {
            sql.append(" and r.conversation_id = :conversationId");
            params.put("conversationId", filter.conversationId());
        }
        if (filter.organizerId() != null) {
            sql.append(" and r.organizer_id = :organizerId");
            params.put("organizerId", filter.organizerId());
        }
        if (filter.status() != null) {
            sql.append(" and r.status = :status");
            params.put("status", filter.status());
        }
        if (filter.box() != null) {
            sql.append(" and r.start_lat between :minLat and :maxLat and r.start_lng between :minLng and :maxLng");
            params.put("minLat", filter.box().minLat());
            params.put("maxLat", filter.box().maxLat());
            params.put("minLng", filter.box().minLng());
            params.put("maxLng", filter.box().maxLng());
        }
        if (filter.from() != null) {
            sql.append(" and r.starts_at >= :from");
            params.put("from", filter.from());
        }
        if (filter.to() != null) {
            sql.append(" and r.starts_at < :to");
            params.put("to", filter.to());
        }
        if (filter.vehicleType() != null) {
            sql.append(" and r.vehicle_type = :vehicleType");
            params.put("vehicleType", filter.vehicleType());
        }
        List<String> words = filter.wordPatterns() == null ? List.of() : filter.wordPatterns();
        for (int i = 0; i < words.size(); i++) {
            String name = "word" + i;
            // Postgres LIKE escapes with a backslash by default; patterns arrive with % and _ escaped.
            sql.append(" and (lower(r.title) like :").append(name)
                    .append(" or lower(coalesce(r.description, '')) like :").append(name)
                    .append(" or exists (select 1 from ride_waypoints w where w.ride_id = r.id and lower(coalesce(w.name, '')) like :")
                    .append(name).append("))");
            params.put(name, words.get(i));
        }
        if (filter.minMeters() != null) {
            sql.append(" and r.route_distance_meters >= :minMeters");
            params.put("minMeters", filter.minMeters());
        }
        if (filter.maxMeters() != null) {
            sql.append(" and r.route_distance_meters <= :maxMeters");
            params.put("maxMeters", filter.maxMeters());
        }
        String duration = "coalesce(r.estimated_duration_minutes, r.route_duration_seconds / 60)";
        if (filter.minDurationMin() != null) {
            sql.append(" and ").append(duration).append(" >= :minDuration");
            params.put("minDuration", filter.minDurationMin());
        }
        if (filter.maxDurationMin() != null) {
            sql.append(" and ").append(duration).append(" <= :maxDuration");
            params.put("maxDuration", filter.maxDurationMin());
        }
        if (filter.difficulties() != null && !filter.difficulties().isEmpty()) {
            sql.append(" and r.difficulty in (:difficulties)");
            params.put("difficulties", filter.difficulties());
        }
        if (filter.hasSpots()) {
            sql.append(" and (r.max_participants is null or r.participant_count < r.max_participants)");
        }
    }

    /**
     * Rides the user takes part in with the given participant role/statuses and ride statuses. A null
     * {@code participantRole} means any role (organizer and rider merged in one order).
     * {@code ascending} orders by {@code starts_at, id} ascending (upcoming) or descending (past).
     */
    List<RideEntity> forParticipant(UUID userId, String participantRole, List<String> participantStatuses,
                                    List<String> rideStatuses, boolean ascending, Cursor after, int limit) {
        StringBuilder sql = new StringBuilder("""
                select r.* from rides r
                  join ride_participants p on p.ride_id = r.id
                 where p.user_id = :userId
                   and p.status in (:participantStatuses) and r.status in (:rideStatuses)""");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("userId", userId);
        if (participantRole != null) {
            sql.append(" and p.role = :role");
            params.put("role", participantRole);
        }
        params.put("participantStatuses", participantStatuses);
        params.put("rideStatuses", rideStatuses);
        String cmp = ascending ? ">" : "<";
        String dir = ascending ? "asc" : "desc";
        if (after != null) {
            sql.append(" and (r.starts_at ").append(cmp).append(" :afterAt or (r.starts_at = :afterAt and r.id ")
                    .append(cmp).append(" :afterId))");
            params.put("afterAt", after.sortKey());
            params.put("afterId", after.id());
        }
        sql.append(" order by r.starts_at ").append(dir).append(", r.id ").append(dir).append(" limit :limit");
        params.put("limit", limit);
        return run(sql.toString(), params);
    }

    @SuppressWarnings("unchecked")
    private List<RideEntity> run(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql, RideEntity.class);
        params.forEach(query::setParameter);
        return new ArrayList<>((List<RideEntity>) query.getResultList());
    }
}
