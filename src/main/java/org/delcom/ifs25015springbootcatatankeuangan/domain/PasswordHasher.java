package org.delcom.ifs25015springbootcatatankeuangan.domain;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Password hashing with a slow, salted algorithm (PBKDF2-HMAC-SHA256, JDK built-in, no external dependency).
 *
 * <p>Why not SHA-256 / MD5: they are fast and unsalted, so attackers can test billions of guesses per second.
 * Here every password gets its own random 16-byte salt and is stretched with 210,000 iterations.</p>
 *
 * <p>Stored format (self-describing, fits {@code VARCHAR(255)}):
 * {@code algorithm$iterations$saltBase64$hashBase64}.</p>
 */
public final class PasswordHasher {

    /** Default algorithm used for new hashes. */
    public static final String DEFAULT_ALGORITHM = "PBKDF2WithHmacSHA256";

    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final String SEPARATOR = "$";
    private static final int PART_COUNT = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /**
     * Hashes a password with a fresh random salt.
     *
     * @param raw plain-text password
     * @return stored hash string
     * @throws IllegalArgumentException if {@code raw} is null
     */
    public static String hash(String raw) {
        return hash(raw, DEFAULT_ALGORITHM);
    }

    /**
     * Hashes a password with the given PBKDF2 algorithm name.
     *
     * @param raw       plain-text password
     * @param algorithm JCA secret-key-factory algorithm, e.g. {@code PBKDF2WithHmacSHA256}
     * @return stored hash string
     * @throws IllegalArgumentException if {@code raw} is null
     * @throws IllegalStateException    if the algorithm is not available
     */
    public static String hash(String raw, String algorithm) {
        if (raw == null) {
            throw new IllegalArgumentException("Password tidak boleh null");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(raw, salt, ITERATIONS, algorithm);
        return algorithm + SEPARATOR + ITERATIONS + SEPARATOR
                + Base64.getEncoder().encodeToString(salt) + SEPARATOR
                + Base64.getEncoder().encodeToString(key);
    }

    /**
     * Checks a plain-text password against a stored hash in constant time.
     *
     * @param raw          plain-text password
     * @param expectedHash value produced by {@link #hash(String)}
     * @return {@code true} when they match; {@code false} for wrong, null, or malformed input
     */
    public static boolean matches(String raw, String expectedHash) {
        if (raw == null || expectedHash == null) {
            return false;
        }
        String[] parts = expectedHash.split("\\" + SEPARATOR, -1);
        if (parts.length != PART_COUNT) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(raw, salt, Integer.parseInt(parts[1]), parts[0]);
            return MessageDigest.isEqual(actual, expected);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return false;
        }
    }

    private static byte[] derive(String raw, byte[] salt, int iterations, String algorithm) {
        PBEKeySpec spec = new PBEKeySpec(raw.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Algoritma hash tidak tersedia: " + algorithm, ex);
        } finally {
            spec.clearPassword();
        }
    }
}
