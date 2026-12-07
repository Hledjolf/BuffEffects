package buffeffects.core.engine;

/**
 * A game's day, for effects that last until a point of it. Each adapter gives its game's numbers, in milliseconds
 * of world time.
 *
 * @param start the world time at which day 1 begins (its midnight)
 * @param day   a day's length
 * @param dawn  how long after midnight dawn comes
 * @param dusk  how long after midnight dusk comes
 */
public record WorldClock(long start, long day, long dawn, long dusk) {
    /**
     * The next time after {@code now} that {@code point} ({@code dawn}, {@code dusk} or {@code end_of_day}) comes,
     * or with no point, {@code days} days from now. At the point itself, it's the next day's.
     */
    public long next(long now, String point, int days) {
        if (point == null) return now + days * day;
        long at = switch (point) {
            case "dawn" -> dawn;
            case "dusk" -> dusk;
            default -> 0; // end_of_day: midnight
        };
        long wait = Math.floorMod(at - Math.floorMod(now - start, day), day);
        return now + (wait == 0 ? day : wait);
    }

    /** "world day 2, 22:12": the day counted from the world's start, and the time on a 24-hour clock. */
    public String text(long time) {
        long since = time - start;
        long minute = Math.floorMod(since, day) * 1440 / day;
        return "world day " + (Math.floorDiv(since, day) + 1) + ", " + two(minute / 60) + ":" + two(minute % 60);
    }

    private static String two(long n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }
}
