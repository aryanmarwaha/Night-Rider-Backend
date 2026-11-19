package in.theriders.identity.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
 * Maps an external provider account (keyed by its stable subject, never by email) to an internal user.
 * Holds only minimal provider metadata; the profile lives in the user service.
 */
@Entity
@Table(
        name = "external_identities",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_external_identities_provider_subject", columnNames = {"provider", "subject"}),
                @UniqueConstraint(name = "uk_external_identities_provider_user", columnNames = {"provider", "user_id"}),
        })
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExternalIdentityEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "provider", nullable = false, updatable = false, length = 20)
    private String provider;

    @Column(name = "subject", nullable = false, updatable = false, length = 255)
    private String subject;

    /** Email reported by the provider at last sign-in (informational only). */
    @Column(name = "provider_email", length = 254)
    private String providerEmail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_login_at", nullable = false)
    private Instant lastLoginAt;

    @Version
    @Column(name = "version")
    private Long version;

    public ExternalIdentityEntity(UUID userId, String provider, String subject, String providerEmail, Instant now) {
        this.userId = userId;
        this.provider = provider;
        this.subject = subject;
        this.providerEmail = providerEmail;
        this.createdAt = now;
        this.lastLoginAt = now;
    }
}
