package in.theriders.chat.core.persistence.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A chat. {@code lastMessageId}/{@code lastActivityAt} are denormalised for the inbox and are written with a bulk
 * update (no version bump), so busy chats don't cause optimistic-lock conflicts with edits of the conversation itself.
 * {@code @DynamicUpdate} makes entity updates write only changed columns, so they never overwrite those fields.
 */
@Entity
@Table(name = "conversations", indexes = @Index(name = "ix_conversations_last_activity", columnList = "last_activity_at"))
@DynamicUpdate
@BatchSize(size = 50)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConversationEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private ConversationType type;

    @Column(name = "title", nullable = false, length = 80)
    private String title;

    @Column(name = "description", length = 500)
    private String description;

    /** Media key of the logo (under {@code conversations/{id}/logo/}). */
    @Column(name = "display_picture_key", length = 300)
    private String displayPictureKey;

    /** Ordered, at most {@code theriders.chat.max-pinned-messages}. Exposed as {@code pinnedMessageIds}. */
    @ElementCollection
    @CollectionTable(name = "conversation_pinned_messages", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "position")
    @BatchSize(size = 50)
    private List<PinnedMessage> pinnedMessages = new ArrayList<>();

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ConversationStatus status;

    @Column(name = "last_message_id")
    private UUID lastMessageId;

    /** Creation time, then the time of the latest message. Inbox sort key. */
    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    public ConversationEntity(UUID id, ConversationType type, String title, String description, UUID createdBy, Instant now) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;
        this.status = ConversationStatus.ACTIVE;
        this.lastActivityAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == ConversationStatus.ACTIVE;
    }

    public boolean isPinned(UUID messageId) {
        return pinnedMessages.stream().anyMatch(pin -> pin.getMessageId().equals(messageId));
    }

    public List<UUID> pinnedMessageIds() {
        return pinnedMessages.stream().map(PinnedMessage::getMessageId).toList();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ConversationEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
