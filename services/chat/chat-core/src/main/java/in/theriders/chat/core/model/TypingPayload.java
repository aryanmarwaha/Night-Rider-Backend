package in.theriders.chat.core.model;

import java.time.Instant;
import java.util.UUID;

/** Ephemeral: show "… is typing" until {@code until} unless refreshed. */
public record TypingPayload(UUID userId, Instant until) {
}
