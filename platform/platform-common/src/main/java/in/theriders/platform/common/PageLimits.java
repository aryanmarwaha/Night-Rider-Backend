package in.theriders.platform.common;

/** Clamps a client-supplied page size into {@code [1, max]}, using {@code defaultSize} when absent. */
public final class PageLimits {

    private PageLimits() {
    }

    public static int clamp(Integer requested, int defaultSize, int max) {
        if (requested == null) return Math.min(defaultSize, max);
        return Math.max(1, Math.min(requested, max));
    }
}
