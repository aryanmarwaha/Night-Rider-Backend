package in.theriders.ride.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A user's participation in a ride (one row per ride and user; status changes keep the row).
 * {@code addedToConversation} records that a ride added this user to the linked chat, so the chat membership is
 * only taken away again if a ride gave it.
 */
@Entity
@Table(name = "ride_participants",
        uniqueConstraints = @UniqueConstraint(name = "uk_ride_participants_ride_user", columnNames = {"ride_id", "user_id"}),
        indexes = @Index(name = "ix_ride_participants_user_status", columnList = "user_id, status"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RideParticipantEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ride_id", nullable = false, updatable = false)
    private RideEntity ride;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private ParticipantRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ParticipantStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "joined_at")
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    @Column(name = "added_to_conversation", nullable = false)
    private boolean addedToConversation;

    @Version
    @Column(name = "version")
    private Long version;

    public RideParticipantEntity(UUID id, RideEntity ride, UUID userId, ParticipantRole role, ParticipantStatus status,
                                 Instant now) {
        this.id = id;
        this.ride = ride;
        this.userId = userId;
        this.role = role;
        this.status = status;
        this.requestedAt = now;
        this.joinedAt = status == ParticipantStatus.JOINED ? now : null;
    }

    public boolean isJoined() {
        return status == ParticipantStatus.JOINED;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RideParticipantEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
