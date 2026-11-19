package in.theriders.identity.core.persistence.entity;

import in.theriders.identity.core.model.IdentifierType;

public enum OtpChannel {
    EMAIL,
    SMS;

    public static OtpChannel of(IdentifierType type) {
        return switch (type) {
            case EMAIL -> EMAIL;
            case PHONE -> SMS;
        };
    }
}
