package in.theriders.pushnotification.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A device that receives push notifications for a user. The FCM token is unique: when a token moves to another
 * account (logout + login as someone else on the same phone) the row is re-pointed, never duplicated.
 */
@Entity
@Table(name = "user_devices", indexes = @Index(name = "ix_user_devices_user", columnList = "user_id"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserDeviceEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "push_token", nullable = false, unique = true, length = 512)
    private String pushToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", nullable = false, length = 16)
    private DevicePlatform platform;

    @Column(name = "app_version", length = 32)
    private String appVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @Version
    @Column(name = "version")
    private Long version;

    public UserDeviceEntity(UUID id, UUID userId, String pushToken, DevicePlatform platform, String appVersion, Instant now) {
        this.id = id;
        this.userId = userId;
        this.pushToken = pushToken;
        this.platform = platform;
        this.appVersion = appVersion;
        this.createdAt = now;
        this.lastSeenAt = now;
    }
}
