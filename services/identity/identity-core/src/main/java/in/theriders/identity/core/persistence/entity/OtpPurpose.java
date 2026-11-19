package in.theriders.identity.core.persistence.entity;

/** Separate purposes so a code issued for one flow can never be accepted by another. */
public enum OtpPurpose {
    LOGIN,
    EMAIL_VERIFICATION,
    PHONE_VERIFICATION,
    PASSWORD_RESET
}
