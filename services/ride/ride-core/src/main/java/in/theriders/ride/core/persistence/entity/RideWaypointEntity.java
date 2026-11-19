package in.theriders.ride.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ride_waypoints")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RideWaypointEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ride_id", nullable = false, updatable = false)
    private RideEntity ride;

    @Column(name = "position", nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 10)
    private WaypointKind kind;

    @Column(name = "lat", nullable = false)
    private double lat;

    @Column(name = "lng", nullable = false)
    private double lng;

    @Column(name = "name", length = 200)
    private String name;

    /** Google Place ID, if the point was picked from Places. */
    @Column(name = "place_id", length = 300)
    private String placeId;

    @Version
    @Column(name = "version")
    private Long version;

    public RideWaypointEntity(UUID id, RideEntity ride, int position, WaypointKind kind, double lat, double lng,
                              String name, String placeId) {
        this.id = id;
        this.ride = ride;
        this.position = position;
        this.kind = kind;
        this.lat = lat;
        this.lng = lng;
        this.name = name;
        this.placeId = placeId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RideWaypointEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
