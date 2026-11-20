package in.theriders.user.core.service.impl;

import in.theriders.media.api.model.MediaPurpose;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.user.api.event.UserDeactivatedEvent;
import in.theriders.user.api.model.UserStatus;
import in.theriders.user.core.model.InvalidProfileFieldException;
import in.theriders.user.core.model.InvalidUsernameException;
import in.theriders.user.core.model.UpdateProfileCommand;
import in.theriders.user.core.model.UserNotFoundException;
import in.theriders.user.core.model.UsernameCheck;
import in.theriders.user.core.model.UsernameTakenException;
import in.theriders.user.core.persistence.entity.UserEntity;
import in.theriders.user.core.persistence.repository.UserRepository;
import in.theriders.user.core.service.UserProfileService;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileServiceImpl implements UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileServiceImpl.class);
    private static final int MAX_LENGTH = 50;
    private static final int MIN_SEARCH_LENGTH = 2;
    private static final int MAX_SEARCH_RESULTS = 30;
    private static final int MAX_BIO = 160;
    private static final int MAX_CITY = 60;

    private final UserRepository userRepository;
    private final MediaStorageService media;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public UserProfileServiceImpl(UserRepository userRepository, MediaStorageService media,
                                  ApplicationEventPublisher events, Clock clock) {
        this.userRepository = userRepository;
        this.media = media;
        this.events = events;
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
        if (command.bio() != null) user.setBio(optional("bio", command.bio(), MAX_BIO));
        if (command.homeCity() != null) user.setHomeCity(optional("homeCity", command.homeCity(), MAX_CITY));
        if (command.username() != null) user.setUsername(username(userId, command.username()));
        if (command.avatarKey() != null && !command.avatarKey().equals(user.getAvatarKey())) {
            String key = media.confirm(MediaPurpose.USER_AVATAR, userId, command.avatarKey()).mediaKey();
            media.deleteAfterCommit(user.getAvatarKey());
            user.setAvatarKey(key);
        }
        if (command.coverKey() != null && !command.coverKey().equals(user.getCoverKey())) {
            String key = media.confirm(MediaPurpose.USER_COVER, userId, command.coverKey()).mediaKey();
            media.deleteAfterCommit(user.getCoverKey());
            user.setCoverKey(key);
        }
        return user;
    }

    @Override
    @Transactional(readOnly = true)
    public UsernameCheck checkUsername(UUID userId, String username) {
        String normalized = UsernameRules.normalize(username == null ? "" : username);
        if (UsernameRules.formatError(normalized) != null) return UsernameCheck.no("INVALID");
        if (UsernameRules.isReserved(normalized)) return UsernameCheck.no("RESERVED");
        if (userRepository.existsByUsernameAndIdNot(normalized, userId)) return UsernameCheck.no("TAKEN");
        return UsernameCheck.ok();
    }

    @Override
    @Transactional(readOnly = true)
    public UploadTicket createAvatarUpload(UUID userId, String contentType, long sizeBytes) {
        activeUser(userId);
        return media.createUpload(MediaPurpose.USER_AVATAR, userId, contentType, sizeBytes);
    }

    @Override
    @Transactional(readOnly = true)
    public UploadTicket createCoverUpload(UUID userId, String contentType, long sizeBytes) {
        activeUser(userId);
        return media.createUpload(MediaPurpose.USER_COVER, userId, contentType, sizeBytes);
    }

    @Override
    @Transactional
    public UserEntity removeAvatar(UUID userId) {
        UserEntity user = activeUser(userId);
        media.deleteAfterCommit(user.getAvatarKey());
        user.setAvatarKey(null);
        return user;
    }

    @Override
    @Transactional
    public UserEntity removeCover(UUID userId) {
        UserEntity user = activeUser(userId);
        media.deleteAfterCommit(user.getCoverKey());
        user.setCoverKey(null);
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
        events.publishEvent(new UserDeactivatedEvent(userId));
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
        return optional(field, value, MAX_LENGTH);
    }

    private static String optional(String field, String value, int max) {
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new InvalidProfileFieldException(field, "must be at most " + max + " characters.");
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Empty clears the username. A taken one is also caught by the unique constraint if two saves race. */
    private String username(UUID userId, String raw) {
        String normalized = UsernameRules.normalize(raw);
        if (normalized.isEmpty()) return null;
        String error = UsernameRules.formatError(normalized);
        if (error != null) throw new InvalidUsernameException(error);
        if (UsernameRules.isReserved(normalized)) throw new InvalidUsernameException("That username is reserved.");
        if (userRepository.existsByUsernameAndIdNot(normalized, userId)) throw new UsernameTakenException();
        return normalized;
    }
}
