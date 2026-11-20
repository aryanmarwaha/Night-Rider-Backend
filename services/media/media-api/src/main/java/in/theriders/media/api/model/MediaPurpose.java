package in.theriders.media.api.model;

import java.util.UUID;

/**
 * What an upload is for. Each purpose has its own key prefix under the owning resource's id, so a key can be
 * checked against the resource it is attached to (a ride image can't be reused as another chat's logo).
 */
public enum MediaPurpose {
    RIDE_IMAGE("rides/%s/images/"),
    CONVERSATION_LOGO("conversations/%s/logo/"),
    MESSAGE_IMAGE("conversations/%s/messages/"),
    USER_AVATAR("users/%s/avatar/"),
    USER_COVER("users/%s/cover/");

    private final String prefixPattern;

    MediaPurpose(String prefixPattern) {
        this.prefixPattern = prefixPattern;
    }

    public String keyPrefix(UUID ownerRef) {
        return prefixPattern.formatted(ownerRef);
    }
}
