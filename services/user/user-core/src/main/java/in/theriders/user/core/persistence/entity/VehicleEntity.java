package in.theriders.user.core.persistence.entity;

import in.theriders.user.core.model.VehicleStyle;
import in.theriders.user.core.model.VehicleType;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/** A bike in a rider's garage. At most one per user has {@code primary = true} (kept by the garage service). */
@Entity
@Table(name = "user_vehicles", indexes = @Index(name = "idx_user_vehicles_user", columnList = "user_id"))
@Getter
@Setter
@NoArgsConstructor
public class VehicleEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private VehicleType type;

    @Column(name = "make", nullable = false, length = 40)
    private String make;

    @Column(name = "model", nullable = false, length = 60)
    private String model;

    @Column(name = "model_year")
    private Integer year;

    @Column(name = "colour", length = 30)
    private String colour;

    @Enumerated(EnumType.STRING)
    @Column(name = "style", length = 20)
    private VehicleStyle style;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Version
    @Column(name = "version")
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof VehicleEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
