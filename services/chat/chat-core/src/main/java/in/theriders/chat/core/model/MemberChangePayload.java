package in.theriders.chat.core.model;

import java.util.List;
import java.util.UUID;

/** {@code member.changed}: members added or whose role changed (full rows), and ids that left / were removed. */
public record MemberChangePayload(List<MemberView> upserted, List<UUID> removed, long memberCount) {
}
