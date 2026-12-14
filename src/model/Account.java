package model;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import util.AppLog;

/**
 * Akun yang sedang masuk (sesi). Data akun disimpan di database MySQL lewat dao.UserDao.
 *  - DEVELOPER (admin/admin) : semua karakter & semua babak terbuka.
 *  - PEMAIN (mis. cecep/123) : harus menamatkan babak Petualangan untuk membuka karakter.
 */
public final class Account {
    private Account() {
    }

    private static User cur;
    private static BufferedImage avatar;

    // ATRIBUSI AI (Claude): signIn/update dibuat dengan bantuan AI saat memisahkan DAO (Db.java dihapus).
    /** Menandai {@code u} sebagai akun yang sedang masuk dan memuat progres Petualangannya. */
    public static void signIn(User u) {
        set(u);
        Progress.setUser(u.username, u.isDeveloper());
    }

    /** Memperbarui data akun yang sedang masuk (setelah profil diubah) tanpa mengganti progres. */
    public static void update(User u) {
        set(u);
    }

    private static void set(User u) {
        cur = u;
        avatar = null;
        if (u != null && u.avatar != null && u.avatar.length > 0) {
            try {
                avatar = ImageIO.read(new ByteArrayInputStream(u.avatar));
            } catch (IOException e) {
                AppLog.warn("Foto profil rusak, memakai foto bawaan", e);
            }
        }
    }

    public static void logout() {
        cur = null;
        avatar = null;
        Progress.setUser(null, false);
    }

    public static boolean isLoggedIn() {
        return cur != null;
    }

    public static User user() {
        return cur;
    }

    public static int id() {
        return cur == null ? -1 : cur.id;
    }

    public static String currentName() {
        return cur == null ? "" : cur.username;
    }

    public static String shownName() {
        return cur == null ? "" : cur.shownName();
    }

    public static BufferedImage avatar() {
        return avatar;
    }

    public static boolean isDeveloper() {
        return cur != null && cur.isDeveloper();
    }
}
