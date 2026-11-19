package in.theriders.identity.core.config;

/**
 * Login-flow variants for the front-end A/B test.
 * <ul>
 *   <li>1 {@link #TWO_STEP}: existing flow only ({@code /identify} then {@code /otp/request}); {@code /identify/send-otp} is disabled.</li>
 *   <li>2 {@link #BOTH}: the existing flow and {@code /identify/send-otp} both work.</li>
 * </ul>
 * All other auth routes work in every variant.
 */
public enum LoginFlowVariant {
    TWO_STEP(1),
    BOTH(2);

    private final int number;

    LoginFlowVariant(int number) {
        this.number = number;
    }

    public int number() {
        return number;
    }

    public boolean autoSendEnabled() {
        return this == BOTH;
    }

    public static LoginFlowVariant parse(String raw) {
        String value = raw.trim();
        for (LoginFlowVariant variant : values()) {
            if (String.valueOf(variant.number).equals(value)
                    || variant.name().equalsIgnoreCase(value.replace('-', '_'))) {
                return variant;
            }
        }
        throw new IllegalArgumentException("Unknown login flow variant '" + raw + "'. Use 1/TWO_STEP or 2/BOTH.");
    }
}
