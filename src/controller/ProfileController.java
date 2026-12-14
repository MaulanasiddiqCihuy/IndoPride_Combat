package controller;

import dao.DaoFactory;
import dao.ScoreDao;
import dao.UserDao;
import exception.AccountException;
import exception.DatabaseException;
import logic.AccountValidator;
import logic.PasswordHasher;
import model.Account;
import model.User;

/**
 * Controller halaman profil: ubah nama, bio, foto, password, hapus akun, dan statistik.
 *
 * <p>ATRIBUSI AI (Claude): dibuat dengan bantuan AI agar ProfilePanel tidak memanggil DAO langsung (syarat 7).</p>
 */
public class ProfileController {
    private final UserDao users;
    private final ScoreDao scores;

    /** Memakai DAO dari {@link DaoFactory}. */
    public ProfileController() {
        this(null, null);
    }

    /** Untuk pengujian. */
    public ProfileController(UserDao users, ScoreDao scores) {
        this.users = users;
        this.scores = scores;
    }

    private UserDao u() {
        return users != null ? users : DaoFactory.users();
    }

    private ScoreDao s() {
        return scores != null ? scores : DaoFactory.scores();
    }

    /** Memuat ulang akun yang sedang masuk dari database. */
    public void refresh() throws DatabaseException {
        if (!Account.isLoggedIn()) return;
        User fresh = u().findById(Account.id());
        if (fresh != null) Account.update(fresh);
    }

    /** UPDATE nama tampil. */
    public void rename(int id, String display, String bio) throws DatabaseException {
        u().updateProfile(id, display, bio);
    }

    /** UPDATE foto profil (PNG). */
    public void changeAvatar(int id, byte[] png) throws DatabaseException {
        u().updateAvatar(id, png);
    }

    /** UPDATE password setelah divalidasi. */
    public void changePassword(int id, String newPassword) throws AccountException, DatabaseException {
        AccountValidator.validatePassword(newPassword);
        u().updatePassword(id, PasswordHasher.hash(newPassword));
    }

    /** DELETE akun (skor ikut terhapus). Akun developer tidak boleh dihapus. */
    public void deleteAccount(User user) throws AccountException, DatabaseException {
        if (user.isDeveloper()) throw new AccountException("AKUN DEVELOPER TIDAK BISA DIHAPUS");
        u().delete(user.id);
    }

    /** {skor terbaik, babak terjauh, jumlah main}. */
    public int[] stats(int userId) throws DatabaseException {
        return s().statsOf(userId);
    }
}
