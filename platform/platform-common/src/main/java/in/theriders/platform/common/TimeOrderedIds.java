package in.theriders.platform.common;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Generates RFC 9562 version 7 UUIDs: a 48-bit Unix-millisecond timestamp followed by random bits.
 * They sort by creation time (both in Postgres and with {@link UUID#compareTo}), which keeps B-tree
 * inserts local and lets ids double as keyset-pagination cursors.
 */
public final class TimeOrderedIds {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TimeOrderedIds() {
    }

    public static UUID newId() {
        long millis = System.currentTimeMillis();
        long randA = RANDOM.nextInt(1 << 12);
        long randB = RANDOM.nextLong();

        long msb = (millis << 16) | (0x7L << 12) | randA;            // 48-bit time | version 7 | 12 random bits
        long lsb = (randB & 0x3FFF_FFFF_FFFF_FFFFL) | 0x8000_0000_0000_0000L; // variant 10 | 62 random bits
        return new UUID(msb, lsb);
    }
}
