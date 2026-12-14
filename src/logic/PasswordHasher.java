package logic;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Hash password SHA-256 (heksadesimal 64 karakter). Password asli tidak pernah disimpan di database. */
public final class PasswordHasher {
    private PasswordHasher() {
    }

    /** Menghitung hash SHA-256 dari teks. */
    public static String hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia di Java ini", e);
        }
    }
}
