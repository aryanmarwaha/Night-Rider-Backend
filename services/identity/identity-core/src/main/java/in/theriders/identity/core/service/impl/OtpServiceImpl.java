package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.model.AuthErrors.OtpDeliveryFailedException;
import in.theriders.identity.core.model.AuthErrors.OtpNotRequestedException;
import in.theriders.identity.core.model.AuthErrors.OtpResendCooldownException;
import in.theriders.identity.core.model.AuthErrors.OtpSendLimitException;
import in.theriders.identity.core.model.IssuedOtp;
import in.theriders.identity.core.model.OtpVerificationResult;
import in.theriders.identity.core.model.Step1Context;
import in.theriders.identity.core.persistence.entity.OtpChallengeEntity;
import in.theriders.identity.core.persistence.entity.OtpChannel;
import in.theriders.identity.core.persistence.entity.OtpPurpose;
import in.theriders.identity.core.persistence.repository.OtpChallengeRepository;
import in.theriders.identity.core.service.OtpDispatcher;
import in.theriders.identity.core.service.OtpService;
import in.theriders.platform.web.security.JwtSupport;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Issue/resend policy: each send supersedes the flow's previous open code; sends are spaced by the resend
 * cooldown and capped per flow. Verification row-locks the open challenge, counts the attempt, and consumes
 * the challenge on success inside the same transaction, so a code can be used only once.
 */
@Service
public class OtpServiceImpl implements OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpServiceImpl.class);

    private final OtpChallengeRepository otpChallengeRepository;
    private final OtpDispatcher dispatcher;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final IdentityProperties.OtpProperties config;
    private final SecretKey hmacKey;
    private final SecureRandom random = new SecureRandom();

    public OtpServiceImpl(OtpChallengeRepository otpChallengeRepository,
                          OtpDispatcher dispatcher,
                          TransactionTemplate transactionTemplate,
                          Clock clock,
                          IdentityProperties properties) {
        this.otpChallengeRepository = otpChallengeRepository;
        this.dispatcher = dispatcher;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.config = properties.otp();
        this.hmacKey = JwtSupport.hmacKey(config.hmacSecret(), "theriders.identity.otp.hmac-secret");
        if (config.length() < 4 || config.length() > 9) {
            throw new IllegalArgumentException("theriders.identity.otp.length must be between 4 and 9");
        }
        if (config.maxAttempts() < 1) {
            throw new IllegalArgumentException("theriders.identity.otp.max-attempts must be >= 1");
        }
        if (config.maxSendsPerFlow() < 1) {
            throw new IllegalArgumentException("theriders.identity.otp.max-sends-per-flow must be >= 1");
        }
    }

    @Override
    public IssuedOtp issue(Step1Context flow, OtpPurpose purpose, boolean resend) {
        String code = generateCode();
        OtpChallengeEntity challenge = transactionTemplate.execute(status -> createChallenge(flow, purpose, resend, code));
        try {
            dispatcher.deliver(flow.identifier(), code, purpose, config.ttl());
        } catch (Exception ex) {
            // A code that never reached the user must not count towards cooldown/send limits or stay usable.
            transactionTemplate.executeWithoutResult(status -> otpChallengeRepository.deleteById(challenge.getId()));
            log.error("otp.delivery.failed channel={} destination={} purpose={} reason={}",
                    challenge.getChannel(), flow.identifier().masked(), purpose, ex.getClass().getSimpleName());
            throw new OtpDeliveryFailedException();
        }
        log.info("otp.sent channel={} destination={} purpose={}",
                challenge.getChannel(), flow.identifier().masked(), purpose);
        return new IssuedOtp(config.ttl(), config.resendCooldown());
    }

    @Override
    public OtpVerificationResult verify(Step1Context flow, OtpPurpose purpose, String code) {
        return transactionTemplate.execute(status -> verifyLocked(flow, purpose, code));
    }

    private OtpChallengeEntity createChallenge(Step1Context flow, OtpPurpose purpose, boolean resend, String code) {
        Instant now = clock.instant();
        List<OtpChallengeEntity> open = otpChallengeRepository.findOpenForUpdate(flow.flowId(), purpose);
        Optional<OtpChallengeEntity> latest =
                otpChallengeRepository.findFirstByFlowIdAndPurposeOrderByCreatedAtDesc(flow.flowId(), purpose);

        if (resend && latest.isEmpty()) throw new OtpNotRequestedException();
        if (latest.isPresent()) {
            Instant availableAt = latest.get().getCreatedAt().plus(config.resendCooldown());
            if (now.isBefore(availableAt)) {
                throw new OtpResendCooldownException(Math.max(Duration.between(now, availableAt).toSeconds(), 1));
            }
        }
        if (otpChallengeRepository.countByFlowIdAndPurpose(flow.flowId(), purpose) >= config.maxSendsPerFlow()) {
            throw new OtpSendLimitException();
        }

        open.forEach(challenge -> challenge.setSupersededAt(now));

        UUID id = UUID.randomUUID();
        String destination = flow.identifier().value();
        return otpChallengeRepository.save(new OtpChallengeEntity(
                id,
                flow.flowId(),
                OtpChannel.of(flow.identifier().type()),
                purpose,
                destination,
                verifierFor(id, purpose, destination, code),
                now,
                now.plus(config.ttl()),
                config.maxAttempts()));
    }

    private OtpVerificationResult verifyLocked(Step1Context flow, OtpPurpose purpose, String code) {
        Instant now = clock.instant();
        List<OtpChallengeEntity> open = otpChallengeRepository.findOpenForUpdate(flow.flowId(), purpose);
        if (open.isEmpty()) return OtpVerificationResult.NOT_FOUND;
        OtpChallengeEntity challenge = open.getFirst();

        // Defence in depth: the challenge must belong to the identifier and channel carried by the signed token.
        if (!challenge.getDestination().equals(flow.identifier().value())
                || challenge.getChannel() != OtpChannel.of(flow.identifier().type())) {
            return OtpVerificationResult.NOT_FOUND;
        }
        if (!now.isBefore(challenge.getExpiresAt())) return OtpVerificationResult.EXPIRED;
        if (challenge.getAttemptCount() >= challenge.getMaxAttempts()) return OtpVerificationResult.ATTEMPTS_EXCEEDED;

        challenge.setAttemptCount(challenge.getAttemptCount() + 1);
        boolean wellFormed = code.length() == config.length() && code.chars().allMatch(Character::isDigit);
        boolean matches = wellFormed && constantTimeEquals(
                challenge.getVerifier(), verifierFor(challenge.getId(), purpose, challenge.getDestination(), code));
        if (!matches) {
            return challenge.getAttemptCount() >= challenge.getMaxAttempts()
                    ? OtpVerificationResult.ATTEMPTS_EXCEEDED
                    : OtpVerificationResult.INVALID;
        }
        challenge.setConsumedAt(now);
        return OtpVerificationResult.VERIFIED;
    }

    private String generateCode() {
        int bound = 1;
        for (int i = 0; i < config.length(); i++) bound *= 10;
        String digits = String.valueOf(random.nextInt(bound));
        return "0".repeat(config.length() - digits.length()) + digits;
    }

    /** Keyed hash bound to the challenge id, purpose and destination; useless without the server-side key. */
    private String verifierFor(UUID challengeId, OtpPurpose purpose, String destination, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey);
            byte[] digest = mac.doFinal(
                    (challengeId + "|" + purpose + "|" + destination + "|" + code).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is not available", ex);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
