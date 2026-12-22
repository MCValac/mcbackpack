package io.github.mcvalac.mcbackpack.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hashes backpack passwords with PBKDF2, so that no backend stores what a player typed.
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2$";
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;

    private PasswordHasher() {
    }

    /**
     * Hashes a password with a fresh salt.
     *
     * @param password The password as typed.
     * @return {@code pbkdf2$iterations$salt$hash}, salt and hash in Base64.
     */
    public static String hash(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = skf.generateSecret(spec).getEncoded();

            return PREFIX + ITERATIONS + "$" +
                    Base64.getEncoder().encodeToString(salt) + "$" +
                    Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash password", e);
        }
    }

    /**
     * Checks a password against a stored hash.
     *
     * @param inputRaw   The password as typed.
     * @param storedHash A value {@link #hash(String)} returned.
     * @return True when they match; false when they differ or the hash is malformed.
     */
    public static boolean verify(String inputRaw, String storedHash) {
        try {
            if (storedHash.startsWith(PREFIX)) {
                String[] parts = storedHash.split("\\$");
                if (parts.length != 4) return false;
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);

                KeySpec spec = new PBEKeySpec(inputRaw.toCharArray(), salt, iterations, KEY_LENGTH);
                SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
                byte[] actual = skf.generateSecret(spec).getEncoded();
                return MessageDigest.isEqual(actual, expected);
            }

            if (!storedHash.contains("$")) return false;
            String[] parts = storedHash.split("\\$");
            if (parts.length != 2) return false;
            String salt = parts[0];
            String expectedHex = parts[1];

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] actual = digest.digest((salt + inputRaw).getBytes(StandardCharsets.UTF_8));
            byte[] expected = hexToBytes(expectedHex);
            return expected != null && MessageDigest.isEqual(actual, expected);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static byte[] hexToBytes(String hex) {
        if (hex.length() % 2 != 0) return null;
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < hex.length(); i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low = Character.digit(hex.charAt(i + 1), 16);
            if (high < 0 || low < 0) return null;
            bytes[i / 2] = (byte) ((high << 4) + low);
        }
        return bytes;
    }
}
