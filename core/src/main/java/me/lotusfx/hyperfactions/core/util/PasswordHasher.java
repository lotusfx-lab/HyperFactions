package me.lotusfx.hyperfactions.core.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PBKDF2 password hashes for password-protected warps. Plaintext passwords are never
 * persisted.
 */
public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 32_000;
    private static final int KEY_LENGTH = 256;

    private PasswordHasher() {
    }

    public static String hash(final String password) {
        if (password == null || password.isEmpty()) {
            return null;
        }
        final byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        final byte[] derived = derive(password.toCharArray(), salt, ITERATIONS);
        return "pbkdf2$" + ITERATIONS + '$'
                + Base64.getEncoder().encodeToString(salt) + '$'
                + Base64.getEncoder().encodeToString(derived);
    }

    public static boolean verify(final String password, final String stored) {
        if (password == null || stored == null) {
            return false;
        }
        final String[] parts = stored.split("\\$");
        if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
            return false;
        }
        try {
            final int iterations = Integer.parseInt(parts[1]);
            final byte[] salt = Base64.getDecoder().decode(parts[2]);
            final byte[] expected = Base64.getDecoder().decode(parts[3]);
            final byte[] actual = derive(password.toCharArray(), salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static byte[] derive(final char[] password, final byte[] salt, final int iterations) {
        try {
            final SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(new PBEKeySpec(password, salt, iterations, KEY_LENGTH))
                    .getEncoded();
        } catch (Exception first) {
            try {
                final SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
                return factory.generateSecret(new PBEKeySpec(password, salt, iterations, KEY_LENGTH))
                        .getEncoded();
            } catch (Exception second) {
                throw new IllegalStateException("PBKDF2 is unavailable", second);
            }
        }
    }
}
