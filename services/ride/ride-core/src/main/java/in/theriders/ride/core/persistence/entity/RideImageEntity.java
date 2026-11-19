package in.theriders.ride.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ride_images")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RideImageEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ride_id", nullable = false, updatable = false)
    private RideEntity ride;

    /** Media key under {@code rides/{rideId}/images/}. */
    @Column(name = "media_key", nullable = false, length = 300, updatable = false)
    private String mediaKey;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "uploaded_by", nullable = false, updatable = false)
    private UUID uploadedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version")
    private Long version;

    public RideImageEntity(UUID id, RideEntity ride, String mediaKey, int position, Integer width, Integer height,
                           String contentType, UUID uploadedBy, Instant now) {
        this.id = id;
        this.ride = ride;
        this.mediaKey = mediaKey;
        this.position = position;
        this.width = width;
        this.height = height;
        this.contentType = contentType;
        this.uploadedBy = uploadedBy;
        this.createdAt = now;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RideImageEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
