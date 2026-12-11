
package wildliferescue.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

    private static final int ITERATIONS = 65_536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    // Creates a secure password hash using a random salt.
    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);

        byte[] hash = pbkdf2(password.toCharArray(), salt, ITERATIONS);

        return ITERATIONS + ":" + Base64.getEncoder().encodeToString(salt)
                + ":" + Base64.getEncoder().encodeToString(hash);
    }

    // Checks whether the entered password matches the stored hash.
    public static boolean verify(String password, String stored) {
        if (password == null || !isValidStored(stored)) return false;

        String[] p = stored.split(":");
        byte[] expected = Base64.getDecoder().decode(p[2]);
        byte[] actual = pbkdf2(password.toCharArray(),
                Base64.getDecoder().decode(p[1]), Integer.parseInt(p[0]));

        return MessageDigest.isEqual(expected, actual);
    }

    // Checks whether the stored password data has a valid format.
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

    // Generates a password hash using PBKDF2.
    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password, salt, iterations, HASH_BITS))
                    .getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Password hashing is unavailable in this Java environment.", e);
        }
    }
}
