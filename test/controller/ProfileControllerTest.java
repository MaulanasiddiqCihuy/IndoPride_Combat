package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import exception.AccountException;
import fake.InMemoryScoreDao;
import fake.InMemoryUserDao;
import logic.PasswordHasher;
import model.User;
import org.junit.jupiter.api.Test;

/** Menguji aturan halaman profil. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ProfileControllerTest {
    @Test
    void keadaanGagal_akunDeveloperTidakBisaDihapus() throws Exception {
        InMemoryUserDao dao = new InMemoryUserDao();
        User dev = new User();
        dev.username = "admin";
        dev.role = "DEV";
        dev.passwordHash = "x";
        dao.insert(dev);
        ProfileController pc = new ProfileController(dao, new InMemoryScoreDao());
        assertThrows(AccountException.class, () -> pc.deleteAccount(dev));
        assertEquals(1, dao.rows.size());
    }

    @Test
    void gantiPasswordMenyimpanHashBaru() throws Exception {
        InMemoryUserDao dao = new InMemoryUserDao();
        User u = new User();
        u.username = "budi";
        u.passwordHash = "lama";
        dao.insert(u);
        ProfileController pc = new ProfileController(dao, new InMemoryScoreDao());
        pc.changePassword(u.id, "baru123");
        assertEquals(PasswordHasher.hash("baru123"), dao.findById(u.id).passwordHash);
        assertThrows(AccountException.class, () -> pc.changePassword(u.id, "12"));
    }
}
