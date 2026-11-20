package in.theriders.user.core.service;

import in.theriders.media.api.model.UploadTicket;
import in.theriders.user.core.model.UpdateProfileCommand;
import in.theriders.user.core.model.UsernameCheck;
import in.theriders.user.core.persistence.entity.UserEntity;
import java.util.List;
import java.util.UUID;

/** Owner/public profile operations used by the users web layer. */
public interface UserProfileService {

    UserEntity getOwnProfile(UUID userId);

    UserEntity getPublicProfile(UUID userId);

    /** Only editable profile fields; null means "leave unchanged". */
    UserEntity updateOwnProfile(UUID userId, UpdateProfileCommand command);

    /** Is {@code username} free for {@code userId}? Your own current username counts as available. */
    UsernameCheck checkUsername(UUID userId, String username);

    UploadTicket createAvatarUpload(UUID userId, String contentType, long sizeBytes);

    UploadTicket createCoverUpload(UUID userId, String contentType, long sizeBytes);

    UserEntity removeAvatar(UUID userId);

    UserEntity removeCover(UUID userId);

    /**
     * Soft delete: status becomes DEACTIVATED; the account can no longer sign in. Publishes
     * {@link in.theriders.user.api.event.UserDeactivatedEvent} so other services clean up.
     */
    void deactivate(UUID userId);

    /**
     * Riders whose name contains {@code query} (case-insensitive), for "add members". Queries shorter than 2
     * characters return nothing; the caller is never included.
     */
    List<UserEntity> searchByName(UUID viewerId, String query, int limit);
}
