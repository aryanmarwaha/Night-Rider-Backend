package in.theriders.chat.core.persistence.entity;

import in.theriders.chat.api.model.ConversationRole;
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

/** A user's membership of a conversation. One row per (conversation, user); leaving keeps the row. */
@Entity
@Table(name = "conversation_members",
        uniqueConstraints = @UniqueConstraint(name = "uk_conversation_members_conversation_user",
                columnNames = {"conversation_id", "user_id"}),
        indexes = @Index(name = "ix_conversation_members_user_status", columnList = "user_id, status"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConversationMemberEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false, updatable = false)
    private ConversationEntity conversation;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private ConversationRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MemberStatus status;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    @Column(name = "last_read_message_id")
    private UUID lastReadMessageId;

    @Column(name = "last_read_at")
    private Instant lastReadAt;

    @Column(name = "muted_until")
    private Instant mutedUntil;

    @Version
    @Column(name = "version")
    private Long version;

    public ConversationMemberEntity(UUID id, ConversationEntity conversation, UUID userId, ConversationRole role, Instant now) {
        this.id = id;
        this.conversation = conversation;
        this.userId = userId;
        this.role = role;
        this.status = MemberStatus.ACTIVE;
        this.joinedAt = now;
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    /** Makes a LEFT/REMOVED member active again as a plain MEMBER. */
    public void reactivate(Instant now) {
        this.status = MemberStatus.ACTIVE;
        this.role = ConversationRole.MEMBER;
        this.joinedAt = now;
        this.leftAt = null;
    }

    public void deactivate(MemberStatus newStatus, Instant now) {
        this.status = newStatus;
        this.leftAt = now;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ConversationMemberEntity that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
