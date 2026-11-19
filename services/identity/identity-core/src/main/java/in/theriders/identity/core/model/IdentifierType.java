package in.theriders.identity.core.model;

import java.util.Optional;

public enum IdentifierType {
    EMAIL("email"),
    PHONE("phone");

    private final String value;

    IdentifierType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<IdentifierType> fromValue(String raw) {
        if (raw == null) return Optional.empty();
        String trimmed = raw.trim();
        for (IdentifierType type : values()) {
            if (type.value.equalsIgnoreCase(trimmed)) return Optional.of(type);
        }
        return Optional.empty();
    }
}
