package com.aryan.shortener.util;

/**
 * Standard Base62 (0-9, a-z, A-Z) encode/decode for turning a numeric id
 * into a short, URL-safe string and back.
 *
 * Deliberately using the natural ordered alphabet rather than a shuffled
 * custom one: since the numeric id itself now comes from a Snowflake-style
 * generator (see IdGeneratorService) rather than a raw DB auto-increment,
 * there's no sequential-guessing concern left for the alphabet to hide.
 */
public final class Base62 {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length();

    private Base62() {
    }

    public static String encode(long value) {
        if (value == 0) {
            return String.valueOf(ALPHABET.charAt(0));
        }
        StringBuilder sb = new StringBuilder();
        long n = value;
        while (n > 0) {
            int remainder = (int) (n % BASE);
            sb.append(ALPHABET.charAt(remainder));
            n /= BASE;
        }
        return sb.reverse().toString();
    }

    public static long decode(String encoded) {
        long result = 0;
        for (int i = 0; i < encoded.length(); i++) {
            int digit = ALPHABET.indexOf(encoded.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("Invalid Base62 character: " + encoded.charAt(i));
            }
            result = result * BASE + digit;
        }
        return result;
    }
}
