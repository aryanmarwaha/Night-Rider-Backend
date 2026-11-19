package in.theriders.user.api.model;

/** Data needed to register a user. At least one of email / phoneNumber is required; names are optional. */
public record RegisterUserCommand(
        String email,
        String phoneNumber,
        boolean emailVerified,
        boolean phoneVerified,
        String firstName,
        String lastName,
        String displayName) {

    public RegisterUserCommand {
        if (email == null && phoneNumber == null) {
            throw new IllegalArgumentException("A user needs at least an email or a phone number");
        }
    }

    public static RegisterUserCommand verifiedEmail(String email) {
        return new RegisterUserCommand(email, null, true, false, null, null, null);
    }

    public static RegisterUserCommand verifiedPhone(String phoneNumber) {
        return new RegisterUserCommand(null, phoneNumber, false, true, null, null, null);
    }
}
