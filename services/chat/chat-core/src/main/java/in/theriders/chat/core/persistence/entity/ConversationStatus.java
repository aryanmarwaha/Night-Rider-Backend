package in.theriders.chat.core.persistence.entity;

/** ARCHIVED conversations are read-only (soft delete). */
public enum ConversationStatus {
    ACTIVE,
    ARCHIVED
}
