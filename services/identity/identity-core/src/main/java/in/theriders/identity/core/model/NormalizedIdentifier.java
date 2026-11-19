package in.theriders.identity.core.model;

/** An identifier that has passed validation and normalisation (lower-case email or E.164 phone). */
public record NormalizedIdentifier(IdentifierType type, String value) {

    /** Safe for logs: {@code r***@example.com}, {@code *******3210}. */
    public String masked() {
        return switch (type) {
            case EMAIL -> {
                int at = value.indexOf('@');
                yield at <= 0 ? "***" : value.charAt(0) + "***" + value.substring(at);
            }
            case PHONE -> "*".repeat(Math.max(value.length() - 4, 0))
                    + value.substring(Math.max(value.length() - 4, 0));
        };
    }

    @Override
    public String toString() {
        return "NormalizedIdentifier(type=" + type + ", value=" + masked() + ")";
    }
}
