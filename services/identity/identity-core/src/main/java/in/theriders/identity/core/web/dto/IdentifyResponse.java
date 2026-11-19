package in.theriders.identity.core.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record IdentifyResponse(
        @JsonProperty("isPasswordSet") boolean isPasswordSet,
        String step1Token,
        Instant validTill) {
}
