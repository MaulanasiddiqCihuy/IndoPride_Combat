package dao;

/**
 * DESIGN PATTERN: Factory (Simple Factory) untuk membuat objek DAO.
 *
 * <p>Alasan (3 kalimat): Pemanggil (controller) cukup meminta "UserDao" atau "ScoreDao" tanpa tahu
 * kelas konkretnya, sehingga ketergantungan ke MySQL hanya ada di satu tempat ini. Pembuatan DAO
 * berpusat di sini, jadi mengganti implementasi cukup mengubah factory, bukan semua layar dan
 * controller. Factory juga menyediakan pintu untuk menyuntikkan DAO palsu saat pengujian.</p>
 *
 * <p>Dua kemungkinan nyata yang membuatnya perlu: (1) JUnit harus berjalan tanpa MySQL menyala
 * sehingga DAO diganti versi di memori lewat {@link #override}; (2) basis data bisa berpindah dari
 * MySQL ke SQLite/H2 (mis. untuk versi tanpa server) dengan membuat implementasi DAO baru saja.</p>
 *
 * <p>ATRIBUSI AI (Claude): pemilihan pattern, kelas ini, dan komentar alasannya dibuat dengan bantuan AI.</p>
 */
public final class DaoFactory {
    private static UserDao userDao;
    private static ScoreDao scoreDao;

    private DaoFactory() {
    }

    /** DAO akun (dibuat sekali, MySQL secara bawaan). */
    public static synchronized UserDao users() {
        if (userDao == null) userDao = new MySqlUserDao();
        return userDao;
    }

    /** DAO papan skor (dibuat sekali, MySQL secara bawaan). */
    public static synchronized ScoreDao scores() {
        if (scoreDao == null) scoreDao = new MySqlScoreDao();
        return scoreDao;
    }

    /** Mengganti DAO (dipakai pengujian). Beri null untuk mengembalikan ke MySQL. */
    public static synchronized void override(UserDao u, ScoreDao s) {
        userDao = u;
        scoreDao = s;
    }
}
