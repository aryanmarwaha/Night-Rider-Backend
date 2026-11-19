package in.theriders.chat.core.persistence.entity;

/** Kind of conversation. Only GROUP is exposed for now; DIRECT is reserved for one-to-one chats. */
public enum ConversationType {
    GROUP,
    DIRECT
}
