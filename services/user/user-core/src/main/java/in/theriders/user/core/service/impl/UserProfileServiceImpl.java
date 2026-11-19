package in.theriders.user.core.service.impl;

import in.theriders.user.api.model.UserStatus;
import in.theriders.user.core.model.InvalidProfileFieldException;
import in.theriders.user.core.model.UpdateProfileCommand;
import in.theriders.user.core.model.UserNotFoundException;
import in.theriders.user.core.persistence.entity.UserEntity;
import in.theriders.user.core.persistence.repository.UserRepository;
import in.theriders.user.core.service.UserProfileService;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileServiceImpl implements UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileServiceImpl.class);
    private static final int MAX_LENGTH = 50;
    private static final int MIN_SEARCH_LENGTH = 2;
    private static final int MAX_SEARCH_RESULTS = 30;

    private final UserRepository userRepository;
    private final Clock clock;

    public UserProfileServiceImpl(UserRepository userRepository, Clock clock) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public UserEntity getOwnProfile(UUID userId) {
        return activeUser(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public UserEntity getPublicProfile(UUID userId) {
        return activeUser(userId);
    }

    @Override
    @Transactional
    public UserEntity updateOwnProfile(UUID userId, UpdateProfileCommand command) {
        UserEntity user = activeUser(userId);
        if (command.displayName() != null) user.setDisplayName(required("displayName", command.displayName(), 2));
        if (command.firstName() != null) user.setFirstName(required("firstName", command.firstName(), 1));
        if (command.middleName() != null) user.setMiddleName(optional("middleName", command.middleName()));
        if (command.lastName() != null) user.setLastName(optional("lastName", command.lastName()));
        return user;
    }

    /** Soft delete: the account is kept for referential/history consistency but can no longer sign in. */
    @Override
    @Transactional
    public void deactivate(UUID userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
        if (user.getStatus() == UserStatus.DEACTIVATED) return;
        user.setStatus(UserStatus.DEACTIVATED);
        user.setDeactivatedAt(clock.instant());
        log.info("users.deactivated userId={}", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserEntity> searchByName(UUID viewerId, String query, int limit) {
        String needle = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        if (needle.length() < MIN_SEARCH_LENGTH) return List.of();
        String escaped = needle.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        int size = Math.clamp(limit, 1, MAX_SEARCH_RESULTS);
        return userRepository.searchByName("%" + escaped + "%", viewerId, UserStatus.ACTIVE, PageRequest.of(0, size));
    }

    private UserEntity activeUser(UUID userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
        if (user.getStatus() != UserStatus.ACTIVE) throw new UserNotFoundException();
        return user;
    }

    private static String required(String field, String value, int minLength) {
        String trimmed = value.trim();
        if (trimmed.length() < minLength) {
            throw new InvalidProfileFieldException(field, "must be at least " + minLength + " characters.");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new InvalidProfileFieldException(field, "must be at most " + MAX_LENGTH + " characters.");
        }
        return trimmed;
    }

    /** Blank clears an optional field. */
    private static String optional(String field, String value) {
        String trimmed = value.trim();
        if (trimmed.length() > MAX_LENGTH) {
            throw new InvalidProfileFieldException(field, "must be at most " + MAX_LENGTH + " characters.");
        }
        return trimmed.isEmpty() ? null : trimmed;
    }
}
