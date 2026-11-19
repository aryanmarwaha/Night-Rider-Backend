package in.theriders.identity.core.service;

import in.theriders.identity.core.model.AuthErrors;
import in.theriders.identity.core.model.IdentifierType;
import in.theriders.identity.core.model.NormalizedIdentifier;
import java.util.Optional;

/**
 * Validates and normalises login identifiers.
 * Email: trimmed and lower-cased only (dots and "+tags" are preserved).
 * Phone: normalised to E.164 ({@code +<country code><number>}).
 */
public interface IdentifierNormalizer {

    /** @throws AuthErrors.InvalidIdentifierException if the value is not a valid email/phone. */
    NormalizedIdentifier normalize(IdentifierType type, String raw);

    /** Normalised email, or empty if invalid. */
    Optional<String> normalizeEmail(String raw);

    /** E.164 phone number, or empty if invalid. */
    Optional<String> normalizePhone(String raw);
}
