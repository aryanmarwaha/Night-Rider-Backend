package in.theriders.user.core.service.impl;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Username format: 3–20 characters of a–z, 0–9, '_' and '.', starting and ending with a letter or digit. */
final class UsernameRules {

    static final int MIN = 3;
    static final int MAX = 20;
    private static final Pattern FORMAT = Pattern.compile("^[a-z0-9](?:[a-z0-9_.]*[a-z0-9])?$");
    private static final Set<String> RESERVED = Set.of(
            "admin", "administrator", "root", "support", "help", "theriders", "the_riders", "riders", "official",
            "staff", "team", "moderator", "mod", "system", "null", "undefined", "me", "settings", "api", "login",
            "logout", "signup", "account", "profile", "security", "privacy", "terms");

    private UsernameRules() {
    }

    /** Trimmed, lower-case, without a leading '@'. */
    static String normalize(String raw) {
        String value = raw.strip();
        if (value.startsWith("@")) value = value.substring(1);
        return value.toLowerCase(Locale.ROOT);
    }

    /** Null when valid, otherwise a user-facing reason. */
    static String formatError(String normalized) {
        if (normalized.length() < MIN || normalized.length() > MAX) {
            return "Usernames are " + MIN + " to " + MAX + " characters.";
        }
        if (!FORMAT.matcher(normalized).matches() || normalized.contains("..")) {
            return "Use letters, numbers, '_' and '.', starting and ending with a letter or number.";
        }
        return null;
    }

    static boolean isReserved(String normalized) {
        return RESERVED.contains(normalized);
    }
}
