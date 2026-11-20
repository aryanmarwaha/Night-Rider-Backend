package in.theriders.pullnotification.core.persistence.entity;

import in.theriders.pullnotification.api.model.PullNotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One notification for one rider. Text is rendered on read from the template + {@code params} (JSON object of
 * strings). Badge targets are copied from the template at send time; {@code clearedBadges} are places whose dot the
 * rider already cleared by opening them.
 */
@Entity
@Table(name = "pull_notifications",
        uniqueConstraints = @UniqueConstraint(name = "uk_pull_notifications_dedupe", columnNames = {"recipient_id", "dedupe_key"}),
        indexes = @Index(name = "ix_pull_notifications_recipient_created", columnList = "recipient_id, created_at, id"))
@Getter
@Setter
@NoArgsConstructor
public class PullNotificationEntity {

    /** UUIDv7 (time-ordered). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "recipient_id", nullable = false, updatable = false)
    private UUID recipientId;

    @Column(name = "template_id", nullable = false, updatable = false)
    private UUID templateId;

    @Column(name = "template_key", nullable = false, updatable = false, length = 60)
    private String templateKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 30)
    private PullNotificationType type;

    @Column(name = "params", columnDefinition = "text")
    private String params;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "badge_targets", nullable = false, length = 100)
    private String badgeTargets = "";

    @Column(name = "cleared_badges", nullable = false, length = 100)
    private String clearedBadges = "";

    @Column(name = "dedupe_key", length = 120)
    private String dedupeKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PullNotificationEntity that)) return false;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }
}
