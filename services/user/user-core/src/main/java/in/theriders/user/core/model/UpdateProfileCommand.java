package in.theriders.user.core.model;

/** Only these fields can be changed by the account owner. Null means "leave unchanged". */
public record UpdateProfileCommand(String displayName, String firstName, String middleName, String lastName) {
}
