package in.theriders.chat.api.model;

/** A member's role in a conversation, highest first. */
public enum ConversationRole {
    OWNER,
    ADMIN,
    MEMBER;

    /** True if this role has at least the rights of {@code other} (OWNER ≥ ADMIN ≥ MEMBER). */
    public boolean atLeast(ConversationRole other) {
        return ordinal() <= other.ordinal();
    }
}
