package in.theriders.user.core.service;

import in.theriders.user.core.model.UpdateProfileCommand;
import in.theriders.user.core.persistence.entity.UserEntity;
import java.util.List;
import java.util.UUID;

/** Owner/public profile operations used by the users web layer. */
public interface UserProfileService {

    UserEntity getOwnProfile(UUID userId);

    UserEntity getPublicProfile(UUID userId);

    /** Only editable profile fields; null means "leave unchanged". */
    UserEntity updateOwnProfile(UUID userId, UpdateProfileCommand command);

    /** Soft delete: status becomes DEACTIVATED; the account can no longer sign in. */
    void deactivate(UUID userId);

    /**
     * Riders whose name contains {@code query} (case-insensitive), for "add members". Queries shorter than 2
     * characters return nothing; the caller is never included.
     */
    List<UserEntity> searchByName(UUID viewerId, String query, int limit);
}
