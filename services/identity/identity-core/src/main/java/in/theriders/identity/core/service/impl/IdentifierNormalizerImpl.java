package in.theriders.identity.core.service.impl;

import in.theriders.identity.core.config.IdentityProperties;
import in.theriders.identity.core.model.AuthErrors.InvalidIdentifierException;
import in.theriders.identity.core.model.IdentifierType;
import in.theriders.identity.core.model.NormalizedIdentifier;
import in.theriders.identity.core.service.IdentifierNormalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Email: trimmed and lower-cased only. Dots and "+tags" are preserved because stripping them is
 * provider-specific and could merge distinct mailboxes.
 * Phone: normalised to E.164 ({@code +<country code><number>}).
 */
@Component
public class IdentifierNormalizerImpl implements IdentifierNormalizer {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern E164_PATTERN = Pattern.compile("^\\+[1-9]\\d{7,14}$");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\-().]");
    private static final Pattern DIGITS = Pattern.compile("\\d+");
    private static final int NATIONAL_NUMBER_LENGTH = 10;

    private final String defaultCallingCode;

    public IdentifierNormalizerImpl(IdentityProperties properties) {
        String code = properties.phone().defaultCountryCallingCode().trim();
        this.defaultCallingCode = code.startsWith("+") ? code.substring(1) : code;
        if (!defaultCallingCode.matches("[1-9]\\d{0,2}")) {
            throw new IllegalArgumentException("theriders.identity.phone.default-country-calling-code must be 1-3 digits");
        }
    }

    @Override
    public NormalizedIdentifier normalize(IdentifierType type, String raw) {
        Optional<String> value = switch (type) {
            case EMAIL -> normalizeEmail(raw);
            case PHONE -> normalizePhone(raw);
        };
        return new NormalizedIdentifier(type, value.orElseThrow(InvalidIdentifierException::new));
    }

    @Override
    public Optional<String> normalizeEmail(String raw) {
        String email = raw.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) return Optional.empty();
        if (email.substring(0, email.indexOf('@')).length() > 64) return Optional.empty();
        return Optional.of(email);
    }

    @Override
    public Optional<String> normalizePhone(String raw) {
        String phone = SEPARATORS.matcher(raw.trim()).replaceAll("");
        if (phone.startsWith("00")) phone = "+" + phone.substring(2);
        String e164;
        if (phone.startsWith("+")) {
            e164 = phone;
        } else if (DIGITS.matcher(phone).matches()) {
            String national = phone.startsWith("0") ? phone.substring(1) : phone;
            if (national.length() != NATIONAL_NUMBER_LENGTH) return Optional.empty();
            e164 = "+" + defaultCallingCode + national;
        } else {
            return Optional.empty();
        }
        return E164_PATTERN.matcher(e164).matches() ? Optional.of(e164) : Optional.empty();
    }
}
