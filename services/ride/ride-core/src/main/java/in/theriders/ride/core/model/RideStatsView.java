package in.theriders.ride.core.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;

/**
 * Riding stats for a profile. Only COMPLETED rides count, where the user was JOINED (rider or organizer).
 * <ul>
 *   <li>{@code distanceMeters}: sum of those rides' planned route distance.</li>
 *   <li>{@code crewCount}: different other riders JOINED on at least one of those rides.</li>
 *   <li>{@code ridesTogether}: only when viewing someone else; completed rides you both rode.</li>
 *   <li>{@code upcomingCount}, {@code savedCount}, {@code topCoRider}: only on your own stats.</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RideStatsView(
        UUID userId,
        long completedRides,
        long distanceMeters,
        long crewCount,
        Long ridesTogether,
        Long upcomingCount,
        Long savedCount,
        TopCoRider topCoRider) {

    /** The rider you've finished the most rides with. */
    public record TopCoRider(UUID userId, String displayName, long ridesTogether) {
    }
}
