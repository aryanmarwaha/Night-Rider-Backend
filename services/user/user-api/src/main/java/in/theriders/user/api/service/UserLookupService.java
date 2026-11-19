package in.theriders.user.api.service;

import in.theriders.user.api.model.UserAccount;
import in.theriders.user.api.model.UserPublicProfile;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Public lookup API of the user service.
 * Identifiers must already be normalised by the caller (lower-case email, E.164 phone).
 */
public interface UserLookupService {

    Optional<UserAccount> findById(UUID id);

    Optional<UserAccount> findByEmail(String normalizedEmail);

    Optional<UserAccount> findByPhoneNumber(String normalizedPhoneNumber);

    /**
     * Batch lookup of public profiles, keyed by user id. Unknown and deactivated users are absent from the map,
     * so callers can use it both to render names and to filter out inactive members.
     */
    Map<UUID, UserPublicProfile> findPublicProfiles(Collection<UUID> ids);
}
