package in.theriders.ratingsandreview.core.persistence.entity;

import in.theriders.ratingsandreview.core.model.FeedbackType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One piece of app feedback from a rider: their star rating (one row per rider, updated in place) or a bug report /
 * suggestion (a new row each time). Device details are optional and only help reproduce bugs.
 */
@Entity
@Table(name = "app_feedback", indexes = {
        @Index(name = "ix_app_feedback_user_type", columnList = "user_id, type"),
        @Index(name = "ix_app_feedback_type_created", columnList = "type, created_at")})
@Getter
@Setter
@NoArgsConstructor
public class AppFeedbackEntity {

    /** UUIDv7 (time-ordered). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 20)
    private FeedbackType type;

    /** 1–5; RATING only. */
    @Column(name = "stars")
    private Integer stars;

    /** Report text, or the optional comment with a rating. */
    @Column(name = "message", columnDefinition = "text")
    private String message;

    @Column(name = "app_version", length = 40)
    private String appVersion;

    @Column(name = "os_version", length = 40)
    private String osVersion;

    @Column(name = "device_model", length = 80)
    private String deviceModel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public AppFeedbackEntity(UUID id, UUID userId, FeedbackType type, Instant now) {
        this.id = id;
        this.userId = userId;
        this.type = type;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof AppFeedbackEntity that)) return false;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
