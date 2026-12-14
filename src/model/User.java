package model;

/** Satu baris akun (tabel users). Dipindah dari Db.User agar lapisan model terpisah dari akses database. */
public class User {
    public int id;
    public String username, role, displayName, bio, created;
    public String passwordHash;     // hanya dipakai saat menyimpan akun baru
    public byte[] avatar;

    public boolean isDeveloper() {
        return "DEV".equals(role);
    }

    public String shownName() {
        return displayName == null || displayName.trim().isEmpty() ? username : displayName;
    }
}
