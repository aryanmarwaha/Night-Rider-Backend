package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.model.AuthErrors.WeakPasswordException;
import in.theriders.identity.core.persistence.entity.PasswordCredentialEntity;
import in.theriders.identity.core.persistence.repository.PasswordCredentialRepository;
import in.theriders.identity.core.service.PasswordService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.function.SingletonSupplier;

@Service
public class PasswordServiceImpl implements PasswordService {

    private static final int MIN_LENGTH = 8;
    private static final int MAX_BYTES = 72;

    private final PasswordCredentialRepository repository;
    private final PasswordEncoder passwordEncoder;

    /** Used to spend comparable time when there is no hash to compare, reducing timing-based enumeration. */
    private final Supplier<String> dummyHash;

    public PasswordServiceImpl(PasswordCredentialRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = SingletonSupplier.of(() -> passwordEncoder.encode("the-riders-timing-" + UUID.randomUUID()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasPassword(UUID userId) {
        return repository.existsById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean verify(UUID userId, String rawPassword) {
        return repository.findById(userId)
                .map(credential -> passwordEncoder.matches(rawPassword, credential.getPasswordHash()))
                .orElseGet(() -> {
                    simulateVerification(rawPassword);
                    return false;
                });
    }

    @Override
    public void simulateVerification(String rawPassword) {
        passwordEncoder.matches(rawPassword, dummyHash.get());
    }

    @Override
    @Transactional
    public void setPassword(UUID userId, String rawPassword) {
        validatePolicy(rawPassword);
        String hash = passwordEncoder.encode(rawPassword);
        repository.findById(userId).ifPresentOrElse(
                existing -> existing.setPasswordHash(hash),
                () -> repository.save(new PasswordCredentialEntity(userId, hash)));
    }

    private static void validatePolicy(String password) {
        if (password.isBlank()) throw new WeakPasswordException("Password must not be blank.");
        if (password.length() < MIN_LENGTH) {
            throw new WeakPasswordException("Password must be at least " + MIN_LENGTH + " characters.");
        }
        // BCrypt only uses the first 72 bytes; reject longer input instead of silently truncating it.
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new WeakPasswordException("Password must be at most " + MAX_BYTES + " bytes.");
        }
    }
}
