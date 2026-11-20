package in.theriders.user.core.model;

/** Result of the as-you-type username check. {@code reason} is set only when not available: INVALID, RESERVED or TAKEN. */
public record UsernameCheck(boolean available, String reason) {

    public static UsernameCheck ok() {
        return new UsernameCheck(true, null);
    }

    public static UsernameCheck no(String reason) {
        return new UsernameCheck(false, reason);
    }
}
