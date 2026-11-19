package in.theriders.chat.core.persistence.entity;

/** Message kinds. SYSTEM messages are created by the server only. */
public enum MessageType {
    PLAIN_TEXT,
    PLAIN_TEXT_WITH_IMAGES,
    RIDE,
    SYSTEM
}
