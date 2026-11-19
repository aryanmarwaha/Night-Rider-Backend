package in.theriders.identity.core.persistence.entity;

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
 * One issued code. Stores an HMAC verifier, never the code. A challenge is usable only while
 * not expired, not consumed, not superseded and under its attempt limit.
 */
@Entity
@Table(
        name = "otp_challenges",
        indexes = {
                @Index(name = "idx_otp_challenges_flow_purpose", columnList = "flow_id, purpose"),
                @Index(name = "idx_otp_challenges_expires_at", columnList = "expires_at"),
        })
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OtpChallengeEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** The Step 1 token's {@code jti}; binds the challenge to one sign-in flow. */
    @Column(name = "flow_id", nullable = false, updatable = false, length = 64)
    private String flowId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, updatable = false, length = 10)
    private OtpChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, updatable = false, length = 30)
    private OtpPurpose purpose;

    /** Normalised email or E.164 phone the code was sent to. */
    @Column(name = "destination", nullable = false, updatable = false, length = 254)
    private String destination;

    @Column(name = "verifier", nullable = false, updatable = false, length = 64)
    private String verifier;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "max_attempts", nullable = false, updatable = false)
    private int maxAttempts;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "superseded_at")
    private Instant supersededAt;

    @Version
    @Column(name = "version")
    private Long version;

    public OtpChallengeEntity(UUID id, String flowId, OtpChannel channel, OtpPurpose purpose, String destination,
                              String verifier, Instant createdAt, Instant expiresAt, int maxAttempts) {
        this.id = id;
        this.flowId = flowId;
        this.channel = channel;
        this.purpose = purpose;
        this.destination = destination;
        this.verifier = verifier;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.maxAttempts = maxAttempts;
        this.attemptCount = 0;
    }
}
