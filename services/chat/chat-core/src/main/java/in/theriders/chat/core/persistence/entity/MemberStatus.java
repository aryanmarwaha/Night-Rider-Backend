package in.theriders.chat.core.persistence.entity;

/** Membership state; the row is kept (and re-activated on re-join) so the unique (conversation, user) constraint holds. */
public enum MemberStatus {
    ACTIVE,
    LEFT,
    REMOVED
}
