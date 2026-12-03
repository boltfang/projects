package com.bankapp.Config;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for password hashing and verification using salted PBKDF2 with HMAC-SHA256.
 * Stored hashes follow the format base64(salt):base64(derivedKey).
 */
public final class PasswordUtil {
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {}

    /**
     * Generates a random 16-byte salt and derives a 256-bit PBKDF2-HMAC-SHA256 key
     * for the given raw password.
     *
     * @param rawPassword plaintext password (must be non-null and at least 8 characters)
     * @return colon-delimited Base64 string containing the salt and derived key hash
     * @throws IllegalArgumentException if rawPassword is null or shorter than 8 characters
     */
    public static String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] derived = pbkdf2(rawPassword.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(derived);
    }

    /**
     * Verifies a plaintext password against a stored base64(salt):base64(hash) string
     * using constant-time byte array comparison.
     *
     * @param rawPassword plaintext password to check
     * @param storedHash previously generated hash string
     * @return true if the password matches the stored hash, false otherwise
     */
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        if (parts.length != 2) {
            return false;
        }
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        byte[] actual = pbkdf2(rawPassword.toCharArray(), salt);
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * Computes a PBKDF2-HMAC-SHA256 derived key for the given password and salt.
     *
     * @param password password character array
     * @param salt cryptographic salt bytes
     * @return derived key bytes
     * @throws IllegalStateException if the JCA PBKDF2-HMAC-SHA256 provider fails
     */
    private static byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Error hashing password", e);
        }
    }
}