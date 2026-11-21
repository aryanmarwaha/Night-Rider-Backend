package in.theriders.ride.core.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A ride. {@code participantCount} (JOINED riders incl. the organizer) is kept on the row and changed under the
 * {@code @Version} check, so two riders racing for the last seat can't both get it.
 * {@code conversationId} references a chat-service conversation (no FK; several rides may share one).
 */
@Entity
@Table(name = "rides", indexes = {
        @Index(name = "ix_rides_status_starts_at", columnList = "status, starts_at"),
        @Index(name = "ix_rides_start_location", columnList = "start_lat, start_lng"),
        @Index(name = "ix_rides_organizer", columnList = "organizer_id"),
        @Index(name = "ix_rides_conversation", columnList = "conversation_id"),
        @Index(name = "ix_rides_vehicle_status_starts", columnList = "vehicle_type, status, starts_at"),
        @Index(name = "ix_rides_distance", columnList = "route_distance_meters")},
        uniqueConstraints = @UniqueConstraint(name = "uk_rides_organizer_client_request",
                columnNames = {"organizer_id", "client_request_id"}))
@BatchSize(size = 50)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RideEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "organizer_id", nullable = false, updatable = false)
    private UUID organizerId;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "description", length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", length = 20)
    private RideDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private RideVisibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "join_policy", nullable = false, length = 30)
    private JoinPolicy joinPolicy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RideStatus status;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    /** IANA zone of the meeting point, for displaying local times. */
    @Column(name = "time_zone", nullable = false, length = 64)
    private String timeZone;

    @Column(name = "estimated_duration_minutes")
    private Integer estimatedDurationMinutes;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    /** Null = unlimited. */
    @Column(name = "max_participants")
    private Integer maxParticipants;

    @Column(name = "participant_count", nullable = false)
    private int participantCount;

    @Embedded
    private RideRoute route;

    @OneToMany(mappedBy = "ride", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    @BatchSize(size = 50)
    private List<RideWaypointEntity> waypoints = new ArrayList<>();

    /** The first image is the cover. */
    @OneToMany(mappedBy = "ride", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    @BatchSize(size = 50)
    private List<RideImageEntity> images = new ArrayList<>();

    @Column(name = "conversation_id")
    private UUID conversationId;

    /** The {@code Idempotency-Key} the organizer's app sent on create; a retry with the same key returns this ride. */
    @Column(name = "client_request_id", length = 64, updatable = false)
    private String clientRequestId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    public RideEntity(UUID id, UUID organizerId, String title, VehicleType vehicleType, RideVisibility visibility,
                      JoinPolicy joinPolicy, Instant startsAt, String timeZone, RideRoute route, Instant now) {
        this.id = id;
        this.organizerId = organizerId;
        this.title = title;
        this.vehicleType = vehicleType;
        this.visibility = visibility;
        this.joinPolicy = joinPolicy;
        this.status = RideStatus.SCHEDULED;
        this.startsAt = startsAt;
        this.timeZone = timeZone;
        this.route = route;
        this.participantCount = 1;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public boolean isFull() {
        return maxParticipants != null && participantCount >= maxParticipants;
    }

    public String coverImageKey() {
        return images.isEmpty() ? null : images.getFirst().getMediaKey();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RideEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
