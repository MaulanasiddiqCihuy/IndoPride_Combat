package controller;

import dao.DaoFactory;
import dao.UserDao;
import exception.AccountException;
import exception.DatabaseException;
import logic.AccountValidator;
import logic.PasswordHasher;
import model.User;

/**
 * Controller login dan daftar akun (lapisan antara view LoginPanel dan DAO).
 *
 * <p>ATRIBUSI AI (Claude): kelas ini dibuat dengan bantuan AI untuk memisahkan alur login/daftar
 * dari kode tampilan (syarat 7, MVC). Aturan lama dari Db.register dan Account.login dipindah ke sini.</p>
 */
public class AuthController {
    private final UserDao users;

    /** Memakai DAO dari {@link DaoFactory}. */
    public AuthController() {
        this(null);
    }

    /** Untuk pengujian: memakai DAO yang diberikan (mis. versi di memori). */
    public AuthController(UserDao users) {
        this.users = users;
    }

    private UserDao dao() {
        return users != null ? users : DaoFactory.users();
    }

    /**
     * Memeriksa username + password.
     *
     * @return akun yang cocok
     * @throws AccountException  bila kosong atau salah
     * @throws DatabaseException bila database bermasalah
     */
    public User login(String username, String password) throws AccountException, DatabaseException {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new AccountException("ISI USERNAME DAN PASSWORD");
        }
        User u = dao().findByCredentials(username.trim().toLowerCase(), PasswordHasher.hash(password));
        if (u == null) throw new AccountException("USERNAME ATAU PASSWORD SALAH");
        return u;
    }

    /**
     * Mendaftarkan akun pemain baru.
     *
     * @throws AccountException  bila username/password tidak valid atau username sudah dipakai
     * @throws DatabaseException bila database bermasalah
     */
    public void register(String username, String password) throws AccountException, DatabaseException {
        String name = AccountValidator.validateUsername(username);
        AccountValidator.validatePassword(password);
        if (dao().findByUsername(name) != null) throw new AccountException("USERNAME SUDAH DIPAKAI");
        User u = new User();
        u.username = name;
        u.displayName = name;
        u.passwordHash = PasswordHasher.hash(password);
        dao().insert(u);
    }
}
