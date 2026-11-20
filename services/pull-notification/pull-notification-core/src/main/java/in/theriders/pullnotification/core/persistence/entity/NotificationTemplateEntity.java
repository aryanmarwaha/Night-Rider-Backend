package in.theriders.pullnotification.core.persistence.entity;

import in.theriders.pullnotification.api.model.PullNotificationType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * One kind of in-app notification. Wording lives in {@link NotificationTemplateTextEntity} (one row per locale).
 * Seeded from {@code notifications/templates.json}; {@code templateKey} is the stable identifier other services use.
 */
@Entity
@Table(name = "pull_notification_templates")
@Getter
@Setter
@NoArgsConstructor
public class NotificationTemplateEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "template_key", nullable = false, unique = true, length = 60)
    private String templateKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private PullNotificationType type;

    /** App icon name, e.g. BELL, RIDE, GARAGE. */
    @Column(name = "icon", nullable = false, length = 30)
    private String icon;

    /** With {placeholders}, e.g. theriders://ride/{rideId}. Null = tapping only marks read. */
    @Column(name = "deep_link", length = 200)
    private String deepLink;

    /** Comma-separated {@code BadgeTarget} names besides BELL (which always applies). */
    @Column(name = "badge_targets", nullable = false, length = 100)
    private String badgeTargets = "";

    /** Also send a visible FCM push. */
    @Column(name = "also_push", nullable = false)
    private boolean alsoPush;

    @Column(name = "ttl_days", nullable = false)
    private int ttlDays = 90;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<NotificationTemplateTextEntity> texts = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof NotificationTemplateEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
