package buffeffects.core.engine;

/**
 * The ecosystem's shared random generator: Marsaglia's xorshift32 with shifts 13, 17 and 5. Shifts and exclusive-or
 * on 32 bits only, so the same seed gives the same numbers in every language. Not for anything secret.
 */
public final class Xorshift32 {
    private static final long MASK = 0xFFFFFFFFL;

    /** The state, an unsigned 32-bit number held in a long; never 0. */
    private long x;

    /** Starts from the low 32 bits of {@code seed}; 0, which xorshift can't leave, becomes 0x9E3779B9. */
    public Xorshift32(long seed) {
        x = seed & MASK;
        if (x == 0) x = 0x9E3779B9L;
    }

    /** The next number, 1 to 2^32 − 1. */
    public long next() {
        x ^= (x << 13) & MASK;
        x ^= x >>> 17;
        x ^= (x << 5) & MASK;
        return x;
    }

    /** The next number, brought into 0 to {@code n} − 1. */
    public int below(int n) {
        return (int) (next() % n);
    }
}
