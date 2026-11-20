package in.theriders.chat.core.web.dto;

import java.time.Instant;

/** {@code mutedUntil}: no pushes for this chat until then; null = not muted. */
public record MyMembershipSettings(Instant mutedUntil) {
}
