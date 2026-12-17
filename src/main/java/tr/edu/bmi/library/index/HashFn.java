package tr.edu.bmi.library.index;

/**
 * Hash utilities for {@link HashIndex} — does not persist data; only computes addresses.
 *
 * <h2>{@link #hash(String, int)} pipeline (Week 12 slides)</h2>
 * <ol>
 *   <li>Convert string to a numeric value (multiply-by-31 per character)</li>
 *   <li>{@link #fold(long)} — add 16-bit chunks</li>
 *   <li>Mod 101, then mod {@code tableSize} → bucket index (home address)</li>
 * </ol>
 *
 * <h2>{@link #nextPrime(int)}</h2>
 * Picks a prime table size ≥ requested value so {@link HashIndex#build(int)} can size
 * {@code title.hash} / {@code author.hash} buckets (~1.35 × expected distinct keys).
 *
 * <p>Used only by {@link HashIndex}; collision resolution is chaining inside {@link HashIndex},
 * not open addressing in this class.</p>
 *
 * @author Reyhan Gökmen
 */
public final class HashFn {

    private HashFn() {
    }

    public static int hash(String key, int tableSize) {
        if (key == null || key.isEmpty()) {
            return 0;
        }
        long numeric = 0;
        for (int i = 0; i < key.length(); i++) {
            numeric = numeric * 31L + key.charAt(i);
        }
        long folded = fold(numeric);
        int mod = (int) (folded % 101);
        if (mod < 0) {
            mod += 101;
        }
        int slot = mod % tableSize;
        return slot < 0 ? slot + tableSize : slot;
    }

    private static long fold(long value) {
        long sum = 0;
        while (value != 0) {
            sum += value & 0xFFFF;
            value >>>= 16;
        }
        return sum;
    }

    public static int nextPrime(int n) {
        if (n < 2) {
            return 2;
        }
        int candidate = n | 1;
        while (!isPrime(candidate)) {
            candidate += 2;
        }
        return candidate;
    }

    private static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        if (n % 2 == 0) {
            return n == 2;
        }
        for (int i = 3; (long) i * i <= n; i += 2) {
            if (n % i == 0) {
                return false;
            }
        }
        return true;
    }
}
