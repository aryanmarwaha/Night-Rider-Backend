package in.theriders.chat.core.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;

/**
 * A chat message. The id is a UUIDv7, so ordering by id is ordering by creation time (used for paging).
 * {@code metadata} is a jsonb column holding {@link MessageMetadata} (images, ride reference, system event);
 * it is mapped as a JSON string and (de)serialised by the service layer with the application's Jackson mapper.
 */
@Entity
@Table(name = "messages",
        uniqueConstraints = @UniqueConstraint(name = "uk_messages_client_message_id",
                columnNames = {"conversation_id", "sender_id", "client_message_id"}),
        indexes = @Index(name = "ix_messages_conversation_id_id", columnList = "conversation_id, id"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MessageEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false, updatable = false)
    private ConversationEntity conversation;

    /** Null only for SYSTEM messages. */
    @Column(name = "sender_id", updatable = false)
    private UUID senderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 30, updatable = false)
    private MessageType messageType;

    @Column(name = "content", columnDefinition = "text")
    private String content;

    @Column(name = "metadata", columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String metadataJson;

    @Column(name = "reply_to_message_id", updatable = false)
    private UUID replyToMessageId;

    /** Client-generated id that makes sending idempotent. Null for SYSTEM messages. */
    @Column(name = "client_message_id", updatable = false)
    private UUID clientMessageId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "edited_at")
    private Instant editedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    @Column(name = "version")
    private Long version;

    public MessageEntity(UUID id, ConversationEntity conversation, UUID senderId, MessageType messageType, String content,
                         String metadataJson, UUID replyToMessageId, UUID clientMessageId, Instant now) {
        this.id = id;
        this.conversation = conversation;
        this.senderId = senderId;
        this.messageType = messageType;
        this.content = content;
        this.metadataJson = metadataJson;
        this.replyToMessageId = replyToMessageId;
        this.clientMessageId = clientMessageId;
        this.createdAt = now;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public UUID conversationId() {
        return conversation.getId();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MessageEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
