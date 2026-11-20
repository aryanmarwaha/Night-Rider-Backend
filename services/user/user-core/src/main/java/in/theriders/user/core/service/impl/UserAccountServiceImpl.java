package in.theriders.user.core.service.impl;

import in.theriders.user.api.model.RegisterUserCommand;
import in.theriders.user.api.event.UserRegisteredEvent;
import in.theriders.user.api.model.UserAccount;
import in.theriders.user.api.model.UserAlreadyExistsException;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.model.UserStatus;
import in.theriders.user.api.service.UserLookupService;
import in.theriders.user.api.service.UserRegistrationService;
import in.theriders.user.api.service.UserVerificationService;
import in.theriders.user.core.persistence.entity.UserEntity;
import in.theriders.user.core.persistence.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountServiceImpl implements UserLookupService, UserRegistrationService, UserVerificationService {

    private static final Logger log = LoggerFactory.getLogger(UserAccountServiceImpl.class);
    private static final int MAX_NAME_LENGTH = 50;

    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public UserAccountServiceImpl(UserRepository userRepository, ApplicationEventPublisher events, Clock clock) {
        this.userRepository = userRepository;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findById(UUID id) {
        return userRepository.findById(id).map(UserAccountServiceImpl::toAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByEmail(String normalizedEmail) {
        return userRepository.findByEmail(normalizedEmail).map(UserAccountServiceImpl::toAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByPhoneNumber(String normalizedPhoneNumber) {
        return userRepository.findByPhoneNumber(normalizedPhoneNumber).map(UserAccountServiceImpl::toAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, UserPublicProfile> findPublicProfiles(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        return userRepository.findAllById(new HashSet<>(ids)).stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .collect(Collectors.toUnmodifiableMap(
                        UserEntity::getId,
                        user -> new UserPublicProfile(user.getId(), user.getDisplayName(), user.getCreatedAt())));
    }

    /**
     * Runs in its own transaction so that a unique-constraint violation caused by a concurrent
     * registration surfaces as {@link UserAlreadyExistsException} without poisoning the caller's transaction.
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public UserAccount register(RegisterUserCommand command) {
        if (command.email() != null && userRepository.findByEmail(command.email()).isPresent()) {
            throw new UserAlreadyExistsException();
        }
        if (command.phoneNumber() != null && userRepository.findByPhoneNumber(command.phoneNumber()).isPresent()) {
            throw new UserAlreadyExistsException();
        }

        Instant now = clock.instant();
        UserEntity entity = new UserEntity();
        entity.setEmail(command.email());
        entity.setPhoneNumber(command.phoneNumber());
        entity.setEmailVerifiedAt(command.email() != null && command.emailVerified() ? now : null);
        entity.setPhoneVerifiedAt(command.phoneNumber() != null && command.phoneVerified() ? now : null);
        entity.setFirstName(cleanName(command.firstName()));
        entity.setLastName(cleanName(command.lastName()));
        entity.setDisplayName(cleanName(command.displayName()));

        UserEntity saved;
        try {
            saved = userRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            // The database constraint is the source of truth; the pre-checks above are only a fast path.
            throw new UserAlreadyExistsException();
        }
        events.publishEvent(new UserRegisteredEvent(saved.getId()));
        log.info("users.registered userId={}", saved.getId());
        return toAccount(saved);
    }

    @Override
    @Transactional
    public void markEmailVerified(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (user.getEmail() != null && user.getEmailVerifiedAt() == null) {
                user.setEmailVerifiedAt(clock.instant());
            }
        });
    }

    @Override
    @Transactional
    public void markPhoneVerified(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (user.getPhoneNumber() != null && user.getPhoneVerifiedAt() == null) {
                user.setPhoneVerifiedAt(clock.instant());
            }
        });
    }

    private static String cleanName(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) trimmed = trimmed.substring(0, MAX_NAME_LENGTH);
        return trimmed.isBlank() ? null : trimmed;
    }

    static UserAccount toAccount(UserEntity user) {
        return new UserAccount(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getDisplayName(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmailVerifiedAt() != null,
                user.getPhoneVerifiedAt() != null,
                user.getStatus());
    }
}
