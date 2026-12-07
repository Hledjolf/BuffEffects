package buffeffects.core.json;

/**
 * An exact decimal number, as JSON and people write them: {@code digits × 10^-scale}, with no trailing zeros in
 * {@code digits}, so equal values are equal objects. Only whole-number arithmetic on 64 bits, so every language's
 * core reads, compares and writes the same numbers.
 * <p>
 * Up to 18 significant digits are exact. Past that the last digits are dropped, but never so that a number gains
 * a rounder value than it had: 0.0010000000000000000000001 still has more than 3 decimals. The effect format
 * takes only numbers far inside that (3 decimals, within ±10^11).
 */
public final class Dec extends Number {
    private static final long serialVersionUID = 1L;
    private static final long TENTH = Long.MAX_VALUE / 10;
    /** Past this the value is 0 or infinite as a double either way, so the scale stops there. */
    private static final int SCALE_LIMIT = 400;
    private static final double[] POWERS = {1e0, 1e1, 1e2, 1e3, 1e4, 1e5, 1e6, 1e7, 1e8, 1e9, 1e10, 1e11, 1e12, 1e13,
            1e14, 1e15, 1e16, 1e17, 1e18, 1e19, 1e20, 1e21, 1e22};

    public static final Dec ZERO = new Dec(false, 0, 0);
    public static final Dec ONE = new Dec(false, 1, 0);

    private final long digits;
    private final int scale;

    private Dec(boolean negative, long magnitude, long s) {
        long m = magnitude;
        if (m == 0) {
            s = 0;
        } else {
            while (m % 10 == 0) {
                m /= 10;
                s--;
            }
        }
        digits = negative ? -m : m;
        scale = (int) Math.max(-SCALE_LIMIT, Math.min(SCALE_LIMIT, s));
    }

    public static Dec of(long v) {
        // The one long without a positive counterpart loses its last digit, as any 19-digit number may.
        return v == Long.MIN_VALUE ? parse(Long.toString(v)) : new Dec(v < 0, Math.abs(v), 0);
    }

    /** The shortest decimal that reads back as {@code v}: 0.1 is 0.1. Not for NaN or infinity. */
    public static Dec of(double v) {
        return parse(Double.toString(v));
    }

    /**
     * Reads an optional sign, digits with at most one point ({@code 5}, {@code 0.5}, {@code .5}, {@code 5.}) and an
     * optional exponent.
     *
     * @throws NumberFormatException for anything else
     */
    public static Dec parse(String t) {
        int n = t.length();
        int i = 0;
        boolean negative = false;
        if (i < n && (t.charAt(i) == '-' || t.charAt(i) == '+')) {
            negative = t.charAt(i) == '-';
            i++;
        }
        long m = 0;
        long s = 0;
        boolean point = false, any = false, full = false, dropped = false;
        for (; i < n; i++) {
            char c = t.charAt(i);
            if (c == '.' && !point) {
                point = true;
                continue;
            }
            if (c < '0' || c > '9') break;
            any = true;
            int d = c - '0';
            if (!full && (m < TENTH || (m == TENTH && d <= 7))) {
                m = m * 10 + d;
                if (point) s++;
            } else {
                full = true;
                if (d != 0) dropped = true;
                if (!point) s--;
            }
        }
        if (any && i < n && (t.charAt(i) == 'e' || t.charAt(i) == 'E')) {
            i++;
            boolean minus = false;
            if (i < n && (t.charAt(i) == '-' || t.charAt(i) == '+')) {
                minus = t.charAt(i) == '-';
                i++;
            }
            int from = i;
            long e = 0;
            for (; i < n && t.charAt(i) >= '0' && t.charAt(i) <= '9'; i++) e = Math.min(1_000_000_000_000L, e * 10 + (t.charAt(i) - '0'));
            if (i == from) throw new NumberFormatException("not a number: " + t);
            s += minus ? e : -e;
        }
        if (!any || i != n) throw new NumberFormatException("not a number: " + t);
        if (dropped && m % 10 == 0) m++;
        return new Dec(negative, m, s);
    }

    /** How many digits it has after the point. */
    public int decimals() {
        return Math.max(0, scale);
    }

    /** -1, 0 or 1. */
    public int signum() {
        return Long.signum(digits);
    }

    /**
     * The number in thousandths (2.5 is 2500): exact when it has at most 3 decimals, else cut towards 0. A number
     * too big for that is the biggest or smallest long.
     */
    public long thousandths() {
        return shifted(3);
    }

    /** The whole part, cut towards 0; the biggest or smallest long when it doesn't fit. */
    @Override
    public long longValue() {
        return shifted(0);
    }

    /** {@code value × 10^places}, cut towards 0, held within a long. */
    private long shifted(int places) {
        long v = digits;
        for (int k = places - scale; k > 0 && v != 0; k--) {
            if (v > TENTH || v < -TENTH) return v > 0 ? Long.MAX_VALUE : Long.MIN_VALUE;
            v *= 10;
        }
        for (int k = scale - places; k > 0 && v != 0; k--) v /= 10;
        return v;
    }

    /** Whether it's a whole number that fits in a long. */
    public boolean isLong() {
        long v = longValue();
        return scale <= 0 && v != Long.MAX_VALUE && v != Long.MIN_VALUE;
    }

    @Override
    public int intValue() {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, longValue()));
    }

    /** Rounded to at most {@code places} decimals, halves away from 0: 0.0005 to 3 places is 0.001. */
    public Dec rounded(int places) {
        if (scale <= places) return this;
        long m = Math.abs(digits);
        for (int k = scale - places; k > 1 && m != 0; k--) m /= 10;
        long up = m % 10 >= 5 ? 1 : 0;
        return new Dec(digits < 0, m / 10 + up, places);
    }

    /** The nearest double. */
    @Override
    public double doubleValue() {
        // Both exact as doubles, so the one division or multiplication rounds correctly.
        if (Math.abs(digits) <= (1L << 53) && Math.abs(scale) < POWERS.length) {
            return scale >= 0 ? digits / POWERS[scale] : digits * POWERS[-scale];
        }
        return Double.parseDouble(digits + "E" + -scale);
    }

    @Override
    public float floatValue() {
        return (float) doubleValue();
    }

    /** Plain digits, never an exponent: {@code 30}, {@code 0.125}, {@code -2}. */
    @Override
    public String toString() {
        String d = Long.toString(Math.abs(digits));
        StringBuilder b = new StringBuilder();
        if (digits < 0) b.append('-');
        if (scale <= 0) {
            b.append(d);
            for (int k = scale; k < 0; k++) b.append('0');
            return b.toString();
        }
        int whole = d.length() - scale;
        if (whole > 0) return b.append(d, 0, whole).append('.').append(d, whole, d.length()).toString();
        b.append("0.");
        for (int k = whole; k < 0; k++) b.append('0');
        return b.append(d).toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Dec && ((Dec) o).digits == digits && ((Dec) o).scale == scale;
    }

    @Override
    public int hashCode() {
        return (int) (digits ^ (digits >>> 32)) * 31 + scale;
    }
}
