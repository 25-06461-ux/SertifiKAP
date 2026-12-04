package models;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

// A barangay staff account. The password is never stored as plain text.
public class Staff implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String salt;          // random value added to the password before hashing
    private final String passwordHash;  // SHA-256 hash of (salt + password)

    public Staff(String username, String password) {
        this.username = username;
        this.salt = generateSalt();
        this.passwordHash = hash(password, salt);
    }

    public String getUsername() { return username; }

    // Hashes the typed password with the same salt and compares it with the stored hash.
    public boolean checkPassword(String password) {
        return passwordHash.equals(hash(password, salt));
    }

    // Creates a random 16-byte salt so two staff with the same password get different hashes.
    private static String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    // One-way SHA-256 hashing of salt + password.
    private static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] result = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
