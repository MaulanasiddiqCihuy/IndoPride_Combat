package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import exception.AccountException;
import fake.InMemoryUserDao;
import model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Menguji alur daftar dan login memakai DAO palsu. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class AuthControllerTest {
    private InMemoryUserDao dao;
    private AuthController auth;

    @BeforeEach
    void siapkan() {
        dao = new InMemoryUserDao();
        auth = new AuthController(dao);
    }

    @Test
    void daftarLaluLoginBerhasil() throws Exception {
        auth.register("Budi_01", "rahasia");
        User u = auth.login("budi_01", "rahasia");
        assertNotNull(u);
        assertEquals("budi_01", u.username);
    }

    @Test
    void keadaanGagal_usernameSudahDipakai() throws Exception {
        auth.register("budi", "abc");
        AccountException e = assertThrows(AccountException.class, () -> auth.register("BUDI", "xyz"));
        assertEquals("USERNAME SUDAH DIPAKAI", e.getMessage());
        assertEquals(1, dao.rows.size());
    }

    @Test
    void keadaanGagal_passwordSalahDanIsianKosong() throws Exception {
        auth.register("budi", "abc");
        assertEquals("USERNAME ATAU PASSWORD SALAH",
                assertThrows(AccountException.class, () -> auth.login("budi", "salah")).getMessage());
        assertEquals("ISI USERNAME DAN PASSWORD",
                assertThrows(AccountException.class, () -> auth.login("", "")).getMessage());
    }

    @Test
    void passwordTidakDisimpanSebagaiTeksAsli() throws Exception {
        auth.register("budi", "abc");
        assertEquals(64, dao.rows.get(0).passwordHash.length());
    }
}
