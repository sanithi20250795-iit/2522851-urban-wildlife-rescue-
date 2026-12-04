package wildliferescue.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Stores passwords safely: a random salt and PBKDF2 (HMAC-SHA256) hash, never the password itself.
 * Stored format: iterations:salt:hash (Base64), which contains no commas so it is safe inside a CSV file.
 */
public final class PasswordHasher {
    private static final int ITERATIONS = 65_536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password.toCharArray(), salt, ITERATIONS);
        return ITERATIONS + ":" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    /** True if the password matches the stored value; false for a wrong password or a malformed stored value. */
    public static boolean verify(String password, String stored) {
        if (password == null || !isValidStored(stored)) return false;
        String[] p = stored.split(":");
        byte[] expected = Base64.getDecoder().decode(p[2]);
        byte[] actual = pbkdf2(password.toCharArray(), Base64.getDecoder().decode(p[1]), Integer.parseInt(p[0]));
        return MessageDigest.isEqual(expected, actual);      // constant-time comparison
    }

    /** True if the text has the iterations:salt:hash shape produced by {@link #hash}. */
    public static boolean isValidStored(String stored) {
        if (stored == null) return false;
        String[] p = stored.split(":");
        if (p.length != 3) return false;
        try {
            int iterations = Integer.parseInt(p[0]);
            Base64.getDecoder().decode(p[1]);
            Base64.getDecoder().decode(p[2]);
            return iterations > 0 && iterations <= 10_000_000;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password, salt, iterations, HASH_BITS)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available on this Java installation", e);
        }
    }
}
