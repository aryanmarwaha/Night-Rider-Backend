package in.theriders.chat.core.web.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Partial update; omitted fields are unchanged. An empty description clears it. */
public record UpdateConversationRequest(
        @Size(max = 80) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String title,
        @Size(max = 500) String description,
        @Size(max = 300) String displayPictureKey) {
}
