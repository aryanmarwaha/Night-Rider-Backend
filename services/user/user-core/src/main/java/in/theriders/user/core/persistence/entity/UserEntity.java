package in.theriders.user.core.persistence.entity;

import in.theriders.user.api.model.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    /** Normalised (trimmed, lower-case) email. Unique; NULLs are allowed for phone/Google-only users. */
    @Column(name = "email", unique = true, length = 254)
    private String email;

    /** E.164 phone number. Unique; NULLs are allowed for email/Google-only users. */
    @Column(name = "phone_number", unique = true, length = 20)
    private String phoneNumber;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "phone_verified_at")
    private Instant phoneVerifiedAt;

    @Column(name = "display_name", length = 50)
    private String displayName;

    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "middle_name", length = 50)
    private String middleName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    /** Public handle, always stored lower-case (so the unique constraint is case-insensitive). Optional. */
    @Column(name = "username", unique = true, length = 20)
    private String username;

    @Column(name = "bio", length = 160)
    private String bio;

    @Column(name = "home_city", length = 60)
    private String homeCity;

    /** Media keys (never URLs); read URLs are presigned per response. */
    @Column(name = "avatar_key", length = 300)
    private String avatarKey;

    @Column(name = "cover_key", length = 300)
    private String coverKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "deactivated_at")
    private Instant deactivatedAt;

    /** Null until first persisted; lets Spring Data treat entities with an assigned UUID as new. */
    @Version
    @Column(name = "version")
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof UserEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
