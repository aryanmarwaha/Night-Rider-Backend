package in.theriders.chat.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One pinned message of a conversation (element of {@code conversation_pinned_messages}). */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PinnedMessage {

    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "pinned_by", nullable = false)
    private UUID pinnedBy;

    @Column(name = "pinned_at", nullable = false)
    private Instant pinnedAt;

    public PinnedMessage(UUID messageId, UUID pinnedBy, Instant pinnedAt) {
        this.messageId = messageId;
        this.pinnedBy = pinnedBy;
        this.pinnedAt = pinnedAt;
    }
}
