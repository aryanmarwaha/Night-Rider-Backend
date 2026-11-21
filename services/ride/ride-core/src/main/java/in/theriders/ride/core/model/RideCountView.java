package in.theriders.ride.core.model;

/**
 * How many rides match a search, for "Show N rides".
 *
 * @param count  number of matches, at most {@code cap}
 * @param capped true when there are more than {@code count} (shown as "999+")
 */
public record RideCountView(int count, boolean capped) {
}
